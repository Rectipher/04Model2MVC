package com.model2.mvc.service.product;

import java.util.List;
import com.model2.mvc.common.Search;
import com.model2.mvc.service.domain.Product;

public interface ProductDao {
    void addProduct(Product product) throws Exception;
    Product getProduct(int prodNo) throws Exception;
    void updateProduct(Product product) throws Exception;
    int getTotalCount(Search search) throws Exception;
    List<Product> getProductList(Search search) throws Exception;
}
