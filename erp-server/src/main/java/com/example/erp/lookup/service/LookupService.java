package com.example.erp.lookup.service;

import com.example.erp.common.vo.DictionaryOptionVO;
import com.example.erp.common.vo.LookupOptionVO;
import com.example.erp.lookup.vo.ProductLookupVO;

import java.util.List;

public interface LookupService {
    List<LookupOptionVO> customers(String keyword);

    List<LookupOptionVO> suppliers(String keyword);

    List<ProductLookupVO> products(String keyword);

    List<ProductLookupVO> finishedProducts(String keyword);

    List<ProductLookupVO> productionMaterials(String keyword);

    List<LookupOptionVO> roles(String keyword);

    List<LookupOptionVO> departments(String keyword);

    List<DictionaryOptionVO> categories(String keyword);

    List<LookupOptionVO> salespersons(String keyword);
}
