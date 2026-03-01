package com.remall.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.remall.dto.AfterSaleApplyDTO;
import com.remall.dto.AfterSaleAuditDTO;
import com.remall.entity.AfterSale;

public interface AfterSaleService extends IService<AfterSale> {

    void applyAfterSale(Long userId, AfterSaleApplyDTO dto);

    void auditAfterSale(Long sellerId, AfterSaleAuditDTO dto);

    void fillReturnLogistics(Long userId, Long afterSaleId, String trackingNumber);

    void confirmReceipt(Long sellerId, Long afterSaleId);

    Page<AfterSale> getMyAfterSales(Long userId, Integer status, Integer page, Integer size);

    Page<AfterSale> getSellerAfterSales(Long sellerId, Integer status, Integer page, Integer size);

    AfterSale getByOrderItemId(Long orderItemId);
}
