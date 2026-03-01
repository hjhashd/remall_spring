package com.remall.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.remall.entity.Category;
import java.util.List;

public interface CategoryService extends IService<Category> {
    List<Category> listAll();
}
