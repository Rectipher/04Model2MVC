package com.model2.mvc.service.product.test;

import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

import com.model2.mvc.common.Search;
import com.model2.mvc.service.domain.Product;
import com.model2.mvc.service.product.ProductService;

/*
 * FileName : ProductServiceTest.java
 *  - JUnit4 + Spring 통합 테스트 (UserServiceTest와 동일한 패턴)
 *  - Bean id/구조 : @Qualifier("productServiceImpl"), commonservice.xml 로딩
 */
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(locations = { "classpath:config/commonservice.xml" })
public class ProductServiceTest {

    @Autowired
    @Qualifier("productServiceImpl")
    private ProductService productService;

    // 테스트에서 사용할 고유 prodNo (Mapper가 시퀀스를 쓰지 않는 설계이므로 직접 지정)
    private int uniqueProdNo() {
        // 충돌 방지를 위해 현재시간 기반 값 사용 (실DB에 동일키가 이미 있으면 다른 값으로 한번 더 시도)
        long now = System.currentTimeMillis();
        return (int)(now % 900000000) + 100000000; // 100,000,000 ~ 999,999,999
    }

    private Product sampleProduct(int prodNo) {
        Product p = new Product();
        p.setProdNo(prodNo);
        p.setProdName("JUnitProd-" + prodNo);
        p.setProdDetail("JUnit detail for " + prodNo);
        p.setManuDate("20250101"); // VARCHAR2(8)  YYYYMMDD
        p.setPrice(12345);
        p.setFileName("test-" + prodNo + ".png");
        return p;
    }

    //@Test
    public void testAddProductAndGetProduct() throws Exception {
        int prodNo = uniqueProdNo();
        Product prod = sampleProduct(prodNo);

        productService.addProduct(prod);

        Product found = productService.getProduct(prodNo);
        Assert.assertNotNull(found);
        Assert.assertEquals(prodNo, found.getProdNo());
        Assert.assertEquals("JUnitProd-" + prodNo, found.getProdName());
        Assert.assertEquals("JUnit detail for " + prodNo, found.getProdDetail());
        Assert.assertEquals("20250101", found.getManuDate());
        Assert.assertEquals(12345, found.getPrice());
        Assert.assertEquals("test-" + prodNo + ".png", found.getFileName());
        // found.getRegDate() 는 DB SYSDATE 이므로 null 아님만 확인해도 충분
        Assert.assertNotNull(found.getRegDate());
    }

    //@Test
    public void testUpdateProduct() throws Exception {
        int prodNo = uniqueProdNo();
        Product prod = sampleProduct(prodNo);
        productService.addProduct(prod);

        Product before = productService.getProduct(prodNo);
        Assert.assertNotNull(before);

        // 수정
        before.setProdName("ChangedName-" + prodNo);
        before.setProdDetail("Changed detail " + prodNo);
        before.setManuDate("20251231");
        before.setPrice(77777);
        before.setFileName("changed-" + prodNo + ".jpg");

        productService.updateProduct(before);

        Product after = productService.getProduct(prodNo);
        Assert.assertNotNull(after);
        Assert.assertEquals("ChangedName-" + prodNo, after.getProdName());
        Assert.assertEquals("Changed detail " + prodNo, after.getProdDetail());
        Assert.assertEquals("20251231", after.getManuDate());
        Assert.assertEquals(77777, after.getPrice());
        Assert.assertEquals("changed-" + prodNo + ".jpg", after.getFileName());
    }

    //@Test
    public void testGetProductList_All() throws Exception {
        // 페이징/검색 기본값
        Search search = new Search();

        // ★ 당신의 매퍼가 #{page}/#{pageSize} 를 받는다면:
        //    아래 두 줄 사용
        search.setCurrentPage(1);
        search.setPageSize(3);

        // ★ 만약 프로젝트가 #{currentPage} 를 사용한다면:
        //    위 두 줄 대신 아래처럼 바꾸세요.
        // search.setCurrentPage(1);
        // search.setPageSize(3);

        Map<String, Object> map = productService.getProductList(search);

        @SuppressWarnings("unchecked")
        List<Product> list = (List<Product>) map.get("list");
        Integer totalCount = (Integer) map.get("totalCount");

        Assert.assertNotNull(list);
        Assert.assertNotNull(totalCount);
        // 페이지 사이즈 이내인지 확인 (데이터 양에 따라 0~pageSize)
        Assert.assertTrue(list.size() >= 0 && list.size() <= 3);
        Assert.assertTrue(totalCount >= list.size());
    }

    //@Test
    public void testGetProductList_ByName() throws Exception {
        // 검색 대상 더미 데이터 주입
        int prodNo = uniqueProdNo();
        Product prod = sampleProduct(prodNo);
        prod.setProdName("AlphaZeta-Kit"); // 검색어에 걸리도록 고정 문자열
        productService.addProduct(prod);

        Search search = new Search();

        // ★ 매퍼가 #{page}/#{pageSize}를 받는 경우:
        search.setCurrentPage(1);
        search.setPageSize(5);

        // ★ 매퍼가 #{currentPage} 사용하는 경우:
        // search.setCurrentPage(1);
        // search.setPageSize(5);

        // 검색 조건: 0 = 이름, 1 = 상세 (내가 제안한 Mapper 기준)
        search.setSearchCondition("0");
        search.setSearchKeyword("AlphaZeta");

        Map<String, Object> map = productService.getProductList(search);

        @SuppressWarnings("unchecked")
        List<Product> list = (List<Product>) map.get("list");
        Integer totalCount = (Integer) map.get("totalCount");

        Assert.assertNotNull(list);
        Assert.assertTrue(list.size() >= 1);
        Assert.assertTrue(totalCount >= list.size());

        // 결과 중 최소 하나는 우리가 넣은 이름을 포함해야 함
        boolean anyMatch = list.stream().anyMatch(p ->
            p.getProdName() != null && p.getProdName().toLowerCase().contains("alphazeta".toLowerCase())
        );
        Assert.assertTrue(anyMatch);
    }

    @Test
    public void testGetProductList_ByDetail_NoHit() throws Exception {
        Search search = new Search();

        // ★ 매퍼 파라미터 명칭에 맞게 설정
        search.setCurrentPage(1);
        search.setPageSize(5);

        // search.setCurrentPage(1);
        // search.setPageSize(5);

        search.setSearchCondition("1");           // 1 = 상세 (Mapper 설계 기준)
        search.setSearchKeyword("no-such-key");   // 존재하지 않을 법한 키워드

        Map<String, Object> map = productService.getProductList(search);

        @SuppressWarnings("unchecked")
        List<Product> list = (List<Product>) map.get("list");
        Integer totalCount = (Integer) map.get("totalCount");

        Assert.assertNotNull(list);
        Assert.assertTrue(list.size() == 0);
        // totalCount 는 0 이상 (다른 데이터 존재 가능)
        Assert.assertNotNull(totalCount);
        Assert.assertTrue(totalCount >= 0);
    }
}
