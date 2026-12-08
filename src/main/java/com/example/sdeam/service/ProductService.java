package com.example.sdeam.service;

import com.example.sdeam.entity.Tag;
import com.example.sdeam.mapper.TagMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

//告诉spring这是一个业务层组件，改对象就会被注册
@Service  //但其实功能上和@component没有区别只是多了业务层这个语义
public class ProductService {
    @Autowired
    private TagMapper tagMapper;

    public List<Tag> getAllTags()
    {
        return tagMapper.findAll();
    }
}
