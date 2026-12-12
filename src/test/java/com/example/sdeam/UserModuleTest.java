package com.example.sdeam;

import com.example.sdeam.dto.UserRequests;
import com.example.sdeam.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.JsonNode;
import java.net.*;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/** 真嵌入式Tomcat + Cookie + Security过滤链 + MySQL，必须在专用隔离库执行。 */
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserModuleTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired jakarta.servlet.ServletContext servletContext;
    @Autowired UserService users;
    @Autowired FriendService friends;
    @Autowired NotificationService notifications;
    @Autowired PlatformTransactionManager transactions;
    static final JsonMapper JSON=JsonMapper.builder().build();
    final String suffix=UUID.randomUUID().toString().substring(0,8);
    final String pass="Password!2026";
    @BeforeEach void isolated() {
        String db=jdbc.queryForObject("SELECT DATABASE()",String.class);
        assertTrue(db.startsWith("sdeam_auth_test_"),"只允许在隔离测试库执行");
    }
    class Browser {
        CookieManager cookies=new CookieManager(null,CookiePolicy.ACCEPT_ALL);
        HttpClient client=HttpClient.newBuilder().cookieHandler(cookies).build();
        String token;
        HttpResponse<String> call(String method,String path,Object body,boolean csrf) throws Exception {
            var builder=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path));
            if(csrf && token!=null) builder.header("X-CSRF-TOKEN",token);
            String value=body==null?"":body instanceof String?(String)body:JSON.writeValueAsString(body);
            builder.header("Content-Type",body instanceof String?"application/x-www-form-urlencoded":"application/json");
            return client.send(builder.method(method,HttpRequest.BodyPublishers.ofString(value)).build(),HttpResponse.BodyHandlers.ofString());
        }
        void csrf() throws Exception { var r=call("GET","/api/user/csrf",null,false);assertEquals(200,r.statusCode());token=JSON.readTree(r.body()).path("token").asString(); }
        void login(String username,String password) throws Exception { csrf();assertEquals(200,call("POST","/api/user/login","username="+URLEncoder.encode(username,java.nio.charset.StandardCharsets.UTF_8)+"&password="+URLEncoder.encode(password,java.nio.charset.StandardCharsets.UTF_8),true).statusCode());csrf(); }
        String session() { return cookies.getCookieStore().getCookies().stream().filter(c->c.getName().equals("JSESSIONID")).findFirst().orElseThrow().getValue(); }
    }
    int user(String prefix) { return users.register(new UserRequests.Register(prefix+suffix,prefix+suffix+"@example.test",pass)).userId(); }
    int status(HttpResponse<String> response) { return response.statusCode(); }
    @Test @Order(1) void registrationValidationAndRollback() throws Exception {
        var b=new Browser();b.csrf();
        var body=Map.of("username","reg"+suffix,"email",suffix+"@example.test","password",pass);
        var r=b.call("POST","/api/user/register",body,true);assertEquals(201,status(r));assertFalse(r.body().contains("password"));
        assertEquals("reg"+suffix, JSON.readTree(r.body()).path("nickname").asString());
        int id=JSON.readTree(r.body()).path("userId").asInt();
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM cart WHERE user_id=?",Integer.class,id));
        assertEquals(401,status(b.call("GET","/api/user/me",null,false)));
        for (var duplicate : List.of(
                Map.of("username", "reg"+suffix, "email", "other"+suffix+"@example.test", "password", pass),
                Map.of("username", "other"+suffix, "email", suffix+"@example.test", "password", pass))) {
            var response = b.call("POST", "/api/user/register", duplicate, true);
            assertEquals(409, status(response));
            assertEquals("用户名或邮箱已存在", JSON.readTree(response.body()).path("message").asString());
        }
        for(var invalid:List.of(Map.of("username","x","email","bad","password","short"),Map.of("username","bad@user","email","good@example.test","password",pass),Map.of("username","validname","email","bad","password",pass),Map.of("username","validname","email","good@example.test","password","中".repeat(25))))
            assertEquals(400,status(b.call("POST","/api/user/register",invalid,true)));
        jdbc.execute("CREATE TRIGGER test_cart_failure BEFORE INSERT ON cart FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='forced rollback'");
        try { assertThrows(Exception.class,()->user("rollback")); } finally { jdbc.execute("DROP TRIGGER test_cart_failure"); }
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM `user` WHERE username=?",Integer.class,"rollback"+suffix));
    }
    @Test @Order(11) void nicknameRegistrationProfileSearchAndIdentity() throws Exception {
        var first = new Browser();
        var second = new Browser();
        first.csrf();
        second.csrf();
        String nameA = "nickA"+suffix, nameB = "nickB"+suffix;
        String shared = "星际旅人"+suffix;
        var accountA = first.call("POST", "/api/user/register",
                Map.of("username", nameA, "nickname", "\u3000"+shared+"\u00a0", "email", nameA+"@example.test", "password", pass), true);
        var accountB = second.call("POST", "/api/user/register",
                Map.of("username", nameB, "nickname", shared, "email", nameB+"@example.test", "password", pass), true);
        assertEquals(201, status(accountA));
        assertEquals(201, status(accountB));
        var a = JSON.readTree(accountA.body());
        var b = JSON.readTree(accountB.body());
        assertEquals(shared, a.path("nickname").asString());
        assertEquals(shared, b.path("nickname").asString());
        first.login(nameA, pass);
        second.login(nameB, pass);
        int idA = a.path("userId").asInt(), idB = b.path("userId").asInt();
        var request = friends.request(idA, idB);
        var incoming = friends.requests(idB, 1, 20).items().get(0);
        assertEquals(shared, incoming.requesterNickname());
        assertEquals(nameA, incoming.requesterUsername());
        friends.handle(idB, request.getFriendshipId(), true);
        assertEquals(idB, friends.list(idA, 1, 20).items().get(0).userId());
        assertEquals(shared, friends.list(idA, 1, 20).items().get(0).nickname());
        String nextNickname = "🌟".repeat(20);
        var rename = first.call("PUT", "/api/user/profile",
                Map.of("nickname", nextNickname, "username", "replacement", "userId", idB, "password", "unrelated"), true);
        assertEquals(200, status(rename));
        var renamed = JSON.readTree(rename.body());
        assertEquals(nameA, renamed.path("username").asString());
        assertEquals(idA, renamed.path("userId").asInt());
        assertEquals(nameA+"@example.test", renamed.path("email").asString());
        String newEmail = nameB+"new@example.test";
        assertEquals(200, status(second.call("PUT", "/api/user/profile",
                Map.of("nickname", nextNickname, "email", newEmail), true)));
        var note = notifications.list(idB, 1, 20).items().get(0);
        assertEquals(nextNickname, note.getSenderNickname());
        assertEquals(nameA, note.getSenderUsername());
        for (String invalid : List.of("", " \t\u3000", "🌟".repeat(21))) {
            assertEquals(400, status(first.call("PUT", "/api/user/profile", Map.of("nickname", invalid), true)));
        }
        assertEquals(400, status(first.call("PUT", "/api/user/profile", Map.of("username", "replacement"), true)));
        assertEquals(409, status(first.call("PUT", "/api/user/profile", Map.of("email", newEmail, "nickname", "will rollback"), true)));
        assertEquals(nextNickname, JSON.readTree(first.call("GET", "/api/user/me", null, false).body()).path("nickname").asString());
        String keyword = URLEncoder.encode(nextNickname, java.nio.charset.StandardCharsets.UTF_8);
        var result = JSON.readTree(first.call("GET", "/api/user/search?keyword="+keyword, null, false).body());
        assertEquals(2, result.path("total").asInt());
        assertEquals(nameA, result.path("items").get(0).path("username").asString());
        assertEquals(nameB, result.path("items").get(1).path("username").asString());
        assertEquals("SELF", result.path("items").get(0).path("relationStatus").asString());
        assertEquals("FRIEND", result.path("items").get(1).path("relationStatus").asString());
        assertFalse(result.path("items").get(1).has("email"));
        assertFalse(result.path("items").get(1).has("passwordHash"));
        assertEquals(401, status(first.call("POST", "/api/user/login", "username="+keyword+"&password="+pass, true)));
        first.login(nameA, pass);
        second.login(newEmail, pass);
    }

    @Test @Order(2) void realLoginSessionsCsrfAndPublicStore() throws Exception {
        user("auth");var b=new Browser();
        assertEquals(401,status(b.call("GET","/api/user/me",null,false)));
        for(String path:List.of("/api/store/home","/api/store/tags","/api/store/search","/api/store/products/1")) assertEquals(200,status(b.call("GET",path,null,false)),path);
        assertEquals(403,status(b.call("POST","/api/user/login","username=none&password=no",false)));
        b.csrf();String old=b.session();
        assertEquals(401,status(b.call("POST","/api/user/login","username=missing&password=wrong",true)));
        assertEquals(401,status(b.call("POST","/api/user/login","username=auth"+suffix+"&password=wrong",true)));
        b.login("auth"+suffix,pass);assertNotEquals(old,b.session());
        var me=b.call("GET","/api/user/me",null,false);assertEquals(200,status(me));assertFalse(me.body().contains("password"));
        assertEquals(403,status(b.call("PUT","/api/user/profile",Map.of("email","new@example.test"),false)));
        assertEquals(204,status(b.call("POST","/api/user/logout",null,true)));
        assertEquals(401,status(b.call("GET","/api/user/me",null,false)));
        b.login("auth"+suffix+"@example.test",pass);assertEquals(200,status(b.call("GET","/api/user/me",null,false)));
        var allowed=b.client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/user/me")).header("Origin","http://localhost:5173").GET().build(),HttpResponse.BodyHandlers.ofString());
        assertEquals("true",allowed.headers().firstValue("Access-Control-Allow-Credentials").orElse(""));
        var denied=b.client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/user/me")).header("Origin","https://evil.invalid").GET().build(),HttpResponse.BodyHandlers.ofString());assertEquals(403,status(denied));
    }
    @Test @Order(3) void profilePasswordInvalidatesAllSessions() throws Exception {
        user("profile");user("conflict");var a=new Browser();var b=new Browser();a.login("profile"+suffix,pass);b.login("profile"+suffix,pass);
        assertEquals(409,status(a.call("PUT","/api/user/profile",Map.of("email","conflict"+suffix+"@example.test"),true)));
        String email="updated"+suffix+"@example.test";
        assertEquals(200,status(a.call("PUT","/api/user/profile",Map.of("email",email,"username","cannotChange"),true)));
        assertTrue(a.call("GET","/api/user/me",null,false).body().contains("profile"+suffix));
        assertEquals(400,status(a.call("PUT","/api/user/password",Map.of("oldPassword","wrong","newPassword","NewPassword2026"),true)));
        assertEquals(204,status(a.call("PUT","/api/user/password",Map.of("oldPassword",pass,"newPassword","NewPassword2026"),true)));
        assertEquals(401,status(a.call("GET","/api/user/me",null,false)));
        assertEquals(401,status(b.call("GET","/api/user/me",null,false)));
        a.login(email,"NewPassword2026");
    }
    @Test @Order(4) void friendshipStateMachineAndStaleRequests() {
        int a=user("friendA"),b=user("friendB"),c=user("friendC");
        assertThrows(Exception.class,()->friends.request(a,a));
        assertThrows(Exception.class,()->friends.request(a,2147483647));
        var f=friends.request(a,b);int old=f.getFriendshipId();
        assertEquals(1,notifications.unread(b));
        assertThrows(Exception.class,()->friends.request(a,b));assertThrows(Exception.class,()->friends.request(b,a));
        assertThrows(Exception.class,()->friends.handle(c,old,true));assertThrows(Exception.class,()->friends.handle(a,old,true));
        friends.handle(b,old,false);var fresh=friends.request(b,a);assertNotEquals(old,fresh.getFriendshipId());
        assertThrows(Exception.class,()->friends.handle(b,old,true));
        friends.handle(a,fresh.getFriendshipId(),true);
        assertTrue(friends.isFriend(a,b));assertTrue(friends.isFriend(b,a));assertFalse(friends.isFriend(a,c));
        assertEquals(a,friends.list(b,1,20).items().get(0).userId());
        assertThrows(Exception.class,()->friends.handle(a,fresh.getFriendshipId(),true));
        assertThrows(Exception.class,()->friends.request(a,b));friends.remove(b,a);assertFalse(friends.isFriend(a,b));
    }
    @Test @Order(5) void notificationsOwnershipPaginationAndTransactions() throws Exception {
        int a=user("messageA"),b=user("messageB");var f=friends.request(a,b);
        var client=new Browser();client.login("messageB"+suffix,pass);
        var result=client.call("GET","/api/notification/list?page=1&pageSize=1",null,false);assertEquals(200,status(result));
        JsonNode item=JSON.readTree(result.body()).path("items").get(0);int id=item.path("notificationId").asInt();assertEquals(f.getFriendshipId(),item.path("referenceId").asInt());
        var other=new Browser();other.login("messageA"+suffix,pass);
        assertEquals(404,status(other.call("PUT","/api/notification/"+id+"/read",null,true)));
        assertEquals(0,JSON.readTree(other.call("GET","/api/notification/list",null,false).body()).path("total").asInt());
        assertEquals(204,status(client.call("PUT","/api/notification/"+id+"/read",null,true)));
        assertEquals(204,status(client.call("PUT","/api/notification/"+id+"/read",null,true)));
        assertEquals(0,notifications.unread(b));
        Integer first=notifications.createNotification(a,b,"GIFT_RECEIVED",999,"礼物待领取");
        assertEquals(first,notifications.createNotification(a,b,"GIFT_RECEIVED",999,"重试"));
        assertEquals(2,notifications.list(b,1,1).total());assertTrue(notifications.list(b,3,1).items().isEmpty());
        assertEquals(204,status(client.call("PUT","/api/notification/read-all",null,true)));assertEquals(0,notifications.unread(b));
        long count=notifications.list(b,1,20).total();
        assertThrows(IllegalStateException.class,()->new TransactionTemplate(transactions).execute(s->{notifications.createNotification(a,b,"GIFT_RECEIVED",1000,"回滚");throw new IllegalStateException();}));
        assertEquals(count,notifications.list(b,1,20).total());
        var search = other.call("GET", "/api/user/search?keyword=messageB"+suffix, null, false);
        assertEquals(200, status(search));
        var found = JSON.readTree(search.body());
        assertEquals(1, found.path("total").asInt());
        assertEquals(b, found.path("items").get(0).path("userId").asInt());
        assertFalse(search.body().contains("email"));
        assertFalse(search.body().contains("password"));
        for (String partial : List.of("message", "MessageB"+suffix, "messageB"+suffix+"%20", "message%25")) {
            var miss = other.call("GET", "/api/user/search?keyword="+partial, null, false);
            assertEquals(200, status(miss));
            assertEquals(0, JSON.readTree(miss.body()).path("total").asInt(), partial);
        }
    }
    @Test @Order(6) void concurrentRequestsAndDatabaseConstraints() throws Exception {
        int a=user("raceA"),b=user("raceB");var pool=Executors.newFixedThreadPool(4);
        try {
            var gate=new CountDownLatch(1);List<Future<Boolean>> results=new ArrayList<>();
            for(int i=0;i<4;i++) {final int n=i;results.add(pool.submit(()->{gate.await();try {friends.request(n%2==0?a:b,n%2==0?b:a);return true;}catch(org.springframework.web.server.ResponseStatusException ex){assertEquals(409,ex.getStatusCode().value());return false;}}));}
            gate.countDown();int successes=0;for(var r:results)if(r.get(15,TimeUnit.SECONDS))successes++;assertEquals(1,successes);
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM friendship WHERE pair_low=LEAST(?,?) AND pair_high=GREATEST(?,?)",Integer.class,a,b,a,b));
            assertThrows(Exception.class,()->jdbc.update("INSERT INTO friendship(requester_id,receiver_id,status,created_at) VALUES (?,?,'PENDING',NOW())",b,a));
            List<Future<Integer>> events=new ArrayList<>();for(int i=0;i<4;i++) events.add(pool.submit(()->notifications.createNotification(a,b,"GIFT_RECEIVED",2000,"并发礼物")));
            var ids=new HashSet<Integer>();for(var e:events)ids.add(e.get(15,TimeUnit.SECONDS));assertEquals(1,ids.size());
            List<Future<Boolean>> registrations=new ArrayList<>();for(int i=0;i<3;i++) registrations.add(pool.submit(()->{try {user("same");return true;}catch(org.springframework.dao.DuplicateKeyException ex){return false;}}));
            successes=0;for(var r:registrations)if(r.get(15,TimeUnit.SECONDS))successes++;assertEquals(1,successes);
        } finally {pool.shutdownNow();}
    }
    @Test @Order(7) void friendNotificationAtomicity() {
        int a=user("atomicA"),b=user("atomicB");
        jdbc.execute("CREATE TRIGGER test_notification_failure BEFORE INSERT ON notification FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='forced rollback'");
        try {assertThrows(Exception.class,()->friends.request(a,b));} finally {jdbc.execute("DROP TRIGGER test_notification_failure");}
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM friendship WHERE requester_id=? AND receiver_id=?",Integer.class,a,b));
        var f=friends.request(a,b);
        jdbc.execute("CREATE TRIGGER test_notification_failure BEFORE INSERT ON notification FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='forced rollback'");
        try {assertThrows(Exception.class,()->friends.handle(b,f.getFriendshipId(),true));} finally {jdbc.execute("DROP TRIGGER test_notification_failure");}
        assertFalse(friends.isFriend(a,b));assertEquals("PENDING",jdbc.queryForObject("SELECT status FROM friendship WHERE friendship_id=?",String.class,f.getFriendshipId()));
    }
    @Test @Order(8) void httpFriendEndpointsAndSecurityBoundaries() throws Exception {
        assertEquals(30,servletContext.getSessionTimeout());
        int a=user("httpA"),b=user("httpB"),c=user("httpC");var sender=new Browser();var receiver=new Browser();var stranger=new Browser();
        sender.login("httpA"+suffix,pass);receiver.login("httpB"+suffix,pass);stranger.login("httpC"+suffix,pass);
        var request=sender.call("POST","/api/friend/request",Map.of("receiverId",b),true);assertEquals(201,status(request));int id=JSON.readTree(request.body()).path("friendshipId").asInt();
        assertEquals(1,JSON.readTree(receiver.call("GET","/api/friend/requests",null,false).body()).path("total").asInt());
        assertEquals(403,status(stranger.call("POST","/api/friend/accept",Map.of("friendshipId",id),true)));
        assertEquals(204,status(receiver.call("POST","/api/friend/reject",Map.of("friendshipId",id),true)));
        request=sender.call("POST","/api/friend/request",Map.of("receiverId",b),true);id=JSON.readTree(request.body()).path("friendshipId").asInt();
        assertEquals(204,status(receiver.call("POST","/api/friend/accept",Map.of("friendshipId",id),true)));
        assertEquals(1,JSON.readTree(sender.call("GET","/api/friend/list",null,false).body()).path("total").asInt());
        assertEquals(204,status(sender.call("DELETE","/api/friend/"+b,null,true)));
        var anon=new Browser();anon.csrf();
        for(String path:List.of("/api/user/search?keyword=http","/api/friend/list","/api/friend/requests","/api/notification/list","/api/notification/unread-count","/api/cart","/api/order","/api/unknown")) assertEquals(401,status(anon.call("GET",path,null,false)),path);
        assertEquals(401,status(anon.call("POST","/api/friend/request",Map.of("receiverId",b),true)));
        // 初始化脚本中 {bcrypt} 前缀测试账号保持可登录。
        anon.login("tester01","SdeamTest!2026");
        var cookie=new Browser().call("GET","/api/user/csrf",null,false).headers().firstValue("set-cookie").orElse("");
        assertTrue(cookie.contains("HttpOnly"));assertTrue(cookie.contains("SameSite=Lax"));
    }
    @Test @Order(9) void concurrentAcceptAndPasswordByteBoundaries() throws Exception {
        int a=user("acceptA"),b=user("acceptB");int id=friends.request(a,b).getFriendshipId();
        var pool=Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> results=new ArrayList<>();for(int i=0;i<2;i++)results.add(pool.submit(()->{try {friends.handle(b,id,true);return true;}catch(org.springframework.web.server.ResponseStatusException e){assertEquals(409,e.getStatusCode().value());return false;}}));
            int successes=0;for(var r:results)if(r.get(15,TimeUnit.SECONDS))successes++;assertEquals(1,successes);assertEquals(1,notifications.unread(a));
        } finally {pool.shutdownNow();}
        assertDoesNotThrow(()->users.register(new UserRequests.Register("bytes"+suffix,"bytes"+suffix+"@example.test","中".repeat(24))));
        assertThrows(Exception.class,()->users.register(new UserRequests.Register("long"+suffix,"long"+suffix+"@example.test","中".repeat(25))));
        assertThrows(Exception.class,()->users.register(new UserRequests.Register("n".repeat(21),"name"+suffix+"@example.test",pass)));
    }

    @Test @Order(10) void notificationRetryAfterCallerSnapshot() {
        int a=user("snapshotA"),b=user("snapshotB");
        var pool=Executors.newSingleThreadExecutor();
        try {
            new TransactionTemplate(transactions).execute(tx->{
                // 调用方可能已开始一致性读取，重复事件必须仍能看到并发提交的通知。
                jdbc.queryForObject("SELECT COUNT(*) FROM notification",Long.class);
                try {
                    Integer committed=pool.submit(()->notifications.createNotification(a,b,"GIFT_RECEIVED",3000,"并发提交")).get(15,TimeUnit.SECONDS);
                    assertEquals(committed,notifications.createNotification(a,b,"GIFT_RECEIVED",3000,"事务重试"));
                } catch(Exception e) { throw new IllegalStateException(e); }
                return null;
            });
        } finally {pool.shutdownNow();}
    }

}
