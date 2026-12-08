package com.example.sdeam;

import com.example.sdeam.entity.Tag;
import com.example.sdeam.mapper.TagMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
@SpringBootTest
public class TagMapperTest {
    @Autowired
    private TagMapper tagMapper;

    @Test
    void testFindAll() {
        List<Tag> tags = tagMapper.findAll();

        for (Tag tag : tags) {
            System.out.println(
                    tag.getTagId() + " " + tag.getName()
            );
        }
    }
}
