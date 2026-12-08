package com.example.sdeam.mapper;

import com.example.sdeam.entity.Tag;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper //标记该接口需要被 MyBatis 扫描并注册
public interface TagMapper {
    List<Tag> findAll();
}
