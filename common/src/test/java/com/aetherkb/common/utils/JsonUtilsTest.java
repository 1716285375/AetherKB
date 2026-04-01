package com.aetherkb.common.utils;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * JsonUtils JSON 工具类测试
 */
class JsonUtilsTest {

    static class TestObject {
        private int id;
        private String name;

        public TestObject() {
        }

        public TestObject(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() {
            return id;
        }

        public void setId(int id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    @Test
    void testToJson() {
        TestObject obj = new TestObject(1, "test");
        String json = JsonUtils.toJson(obj);
        
        assertThat(json).isNotNull();
        assertThat(json).contains("\"id\":1");
        assertThat(json).contains("\"name\":\"test\"");
    }

    @Test
    void testToJsonWithNull() {
        String json = JsonUtils.toJson(null);
        assertThat(json).isNull();
    }

    @Test
    void testFromJson() {
        String json = "{\"id\":1,\"name\":\"test\"}";
        TestObject obj = JsonUtils.fromJson(json, TestObject.class);
        
        assertThat(obj).isNotNull();
        assertThat(obj.getId()).isEqualTo(1);
        assertThat(obj.getName()).isEqualTo("test");
    }

    @Test
    void testFromJsonWithNull() {
        TestObject obj = JsonUtils.fromJson(null, TestObject.class);
        assertThat(obj).isNull();
    }

    @Test
    void testFromJsonWithEmptyString() {
        TestObject obj = JsonUtils.fromJson("", TestObject.class);
        assertThat(obj).isNull();
    }

    @Test
    void testFromJsonToList() {
        String json = "[{\"id\":1,\"name\":\"test1\"},{\"id\":2,\"name\":\"test2\"}]";
        List<TestObject> list = JsonUtils.fromJsonToList(json, TestObject.class);
        
        assertThat(list).isNotNull();
        assertThat(list.size()).isEqualTo(2);
        assertThat(list.get(0).getId()).isEqualTo(1);
        assertThat(list.get(0).getName()).isEqualTo("test1");
        assertThat(list.get(1).getId()).isEqualTo(2);
        assertThat(list.get(1).getName()).isEqualTo("test2");
    }

    @Test
    void testFromJsonToListWithEmptyList() {
        String json = "[]";
        List<TestObject> list = JsonUtils.fromJsonToList(json, TestObject.class);
        
        assertThat(list).isNotNull();
        assertThat(list).isEmpty();
    }

    @Test
    void testFromJsonToListWithNull() {
        List<TestObject> list = JsonUtils.fromJsonToList(null, TestObject.class);
        assertThat(list).isNotNull();
        assertThat(list).isEmpty();
    }

    @Test
    void testToBytes() {
        TestObject obj = new TestObject(1, "test");
        byte[] bytes = JsonUtils.toBytes(obj);
        
        assertThat(bytes).isNotNull();
        assertThat(bytes.length).isGreaterThan(0);
    }

    @Test
    void testFromBytes() {
        TestObject obj = new TestObject(1, "test");
        byte[] bytes = JsonUtils.toBytes(obj);
        TestObject result = JsonUtils.fromBytes(bytes, TestObject.class);
        
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1);
        assertThat(result.getName()).isEqualTo("test");
    }

    @Test
    void testGetObjectMapper() {
        assertThat(JsonUtils.getObjectMapper()).isNotNull();
    }
}
