package cn.edu.scau.mis;

import cn.edu.scau.mis.entity.Category;
import cn.edu.scau.mis.mapper.CategoryMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class CategoryMapperTest {

    @Autowired
    private CategoryMapper categoryMapper;

    @Test
    void testSelectList() {
        List<Category> list = categoryMapper.selectList(null, null, null);
        assertNotNull(list);
        assertTrue(list.size() >= 5, "种子数据应至少5条分类");
        System.out.println("分类数量: " + list.size());
        list.forEach(c -> System.out.println(c.getId() + " - " + c.getCode() + " - " + c.getName()));
    }

    @Test
    void testSelectByCode() {
        Category c = categoryMapper.selectByCode("BEV");
        assertNotNull(c);
        assertEquals("饮料", c.getName());
    }

    @Test
    void testDynamicQuery() {
        // 覆盖 <if> 分支：只按 status 筛选
        List<Category> enabled = categoryMapper.selectList(null, null, 1);
        assertTrue(enabled.size() >= 4);
    }
}