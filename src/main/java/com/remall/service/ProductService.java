package com.remall.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.remall.common.result.PageResult; // Ensure this is imported
import com.remall.dto.ProductDTO;
import com.remall.entity.Product;
import com.remall.vo.ProductVO;

public interface ProductService extends IService<Product> {
    PageResult<ProductVO> page(int pageNum, int pageSize);

    Product create(ProductDTO productDTO);

    ProductVO getDetail(Long id);

    void toggleFavorite(Long id);

    PageResult<Product> getFavorites(int page, int size);
}
