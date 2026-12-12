# 交易接口

前缀为 `/api/trade`。所有操作使用当前 Session，写请求携带 CSRF 令牌。金额由服务器计算。接口直接返回 DTO，写操作表中标为“无正文”时返回 204。

| 方法 | 路径 | 输入 | 响应 |
| --- | --- | --- | --- |
| GET | `/cart` | 无 | Cart |
| POST | `/cart/items` | productId、可选 purchaseType 和 recipientId | 无正文 |
| PUT | `/cart/items/{id}` | purchaseType、可选 recipientId | 无正文 |
| DELETE | `/cart/items/{id}` | 购物项 ID | 无正文 |
| DELETE | `/cart` | 无 | 无正文 |
| GET | `/checkout` | 无 | Cart |
| POST | `/orders` | snapshot、requestKey、paymentMethod | Receipt |
| POST | `/orders/{id}/cancel` | 订单 ID | 无正文 |
| GET | `/orders` | filter、page、pageSize | PageDTO&lt;Receipt&gt; |
| GET | `/orders/{id}` | 订单 ID | Receipt |
| POST | `/orders/{id}/pay` | 订单 ID | Receipt |
| GET | `/library` | 无 | List&lt;Holding&gt; |
| GET | `/library/{id}` | libraryId | Holding |
| POST | `/library/{id}/refund` | libraryId | 无正文 |
| GET | `/gifts` | 无 | List&lt;Present&gt; |
| POST | `/gifts/{id}/accept` | giftId | 无正文 |
| POST | `/gifts/{id}/decline` | giftId | 无正文 |

购物车返回 items、totalAmount、snapshot、pendingOrderId。商品行包含 cartItemId、商品展示资料、购买方式、接收者、owned、problem、原价、折扣、成交价和本次实际包含的 components。商品详情加购仅提交 productId，初始用途由服务器按[结算规则](transaction-module.md#结算与计价)确定。礼物未指定好友时允许保存在购物车。选择 SELF 会清空 recipientId。只有预览成功才可确认。

创建订单提交预览返回的 snapshot、16～64 位字母数字或连字符组成的客户端请求键，以及 WECHAT 或 ALIPAY。一次确认和网络重试复用同一键。返回 Receipt 的 orderId、status、totalAmount、paymentMethod、createdAt、expiresAt、remainingSeconds 和 items。订单明细包含快照和退款记录；旧订单可能缺少组成快照。过期支付若由本次调用取消，返回 CANCELLED 订单。定时任务已取消的订单再次支付返回 409。

订单列表分类为 ALL、PENDING_PAYMENT、PAID，默认每页 20 条，上限 100。游戏库列表及礼物列表返回数组。Holding 的 refundProblem 为空表示允许普通退款。Present 包含 giftId、商品名称、赠送者、接收者、金额与状态。购物项和订单行保留 recipientName 作为原用户名，并附 recipientNickname。礼物附 senderNickname、recipientNickname，保留 senderName 和 recipientName 作为用户名。领取或拒收完成后重新获取礼物列表。

业务冲突返回 409，可显示错误正文的 message。参数错误返回 400，未登录返回 401，CSRF 失败返回 403。按归属查询不到的订单、游戏库记录和礼物返回 404。完整字段以 [DTO](../../src/main/java/com/example/sdeam/dto/Trade.java) 和 [Controller](../../src/main/java/com/example/sdeam/controller/TradeController.java) 为准。
