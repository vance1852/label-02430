package com.obs.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.obs.mock.config.JettyServer;
import com.obs.mock.model.ErrorResponse;
import com.obs.mock.model.ListObjectsResponse;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * OBS Controller 集成测试
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ObsControllerTest {
    
    private static final int TEST_PORT = 18080;
    private static final String BASE_URL = "http://localhost:" + TEST_PORT + "/obs";
    private static final String TEST_STORAGE_PATH = "./test-data/buckets";
    
    private static JettyServer server;
    private static Client client;
    private static ObjectMapper objectMapper;
    
    @BeforeAll
    static void setUp() throws Exception {
        // 清理测试目录
        cleanTestDirectory();
        
        // 启动测试服务器
        server = new JettyServer(TEST_PORT, TEST_STORAGE_PATH);
        server.start();
        
        // 等待服务器启动
        Thread.sleep(2000);
        
        // 创建 HTTP 客户端
        client = ClientBuilder.newClient();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }
    
    @AfterAll
    static void tearDown() throws Exception {
        if (client != null) {
            client.close();
        }
        if (server != null) {
            server.stop();
        }
        // 清理测试目录
        cleanTestDirectory();
    }
    
    private static void cleanTestDirectory() {
        Path testDir = Path.of(TEST_STORAGE_PATH);
        if (Files.exists(testDir)) {
            try (Stream<Path> walk = Files.walk(testDir)) {
                walk.sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                        } catch (IOException e) {
                            // ignore
                        }
                    });
            } catch (IOException e) {
                // ignore
            }
        }
    }
    
    @Test
    @Order(1)
    @DisplayName("上传文件 - 正常场景")
    void testPutObject_Success() {
        String bucket = "test-bucket";
        String objectKey = "test-file.txt";
        String content = "Hello, OBS Mock Service!";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .put(Entity.entity(content, MediaType.TEXT_PLAIN));
        
        assertEquals(200, response.getStatus());
        assertNotNull(response.getHeaderString("ETag"));
        assertNotNull(response.getHeaderString("x-obs-request-id"));
        
        response.close();
    }
    
    @Test
    @Order(2)
    @DisplayName("上传文件 - 多级路径")
    void testPutObject_NestedPath() {
        String bucket = "test-bucket";
        String objectKey = "folder1/folder2/nested-file.txt";
        String content = "Nested file content";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .put(Entity.entity(content, MediaType.TEXT_PLAIN));
        
        assertEquals(200, response.getStatus());
        response.close();
    }
    
    @Test
    @Order(3)
    @DisplayName("下载文件 - 正常场景")
    void testGetObject_Success() {
        String bucket = "test-bucket";
        String objectKey = "test-file.txt";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .get();
        
        assertEquals(200, response.getStatus());
        assertEquals("text/plain", response.getHeaderString("Content-Type"));
        assertNotNull(response.getHeaderString("Content-Length"));
        assertNotNull(response.getHeaderString("Content-Disposition"));
        assertNotNull(response.getHeaderString("ETag"));
        
        String content = response.readEntity(String.class);
        assertEquals("Hello, OBS Mock Service!", content);
        
        response.close();
    }
    
    @Test
    @Order(4)
    @DisplayName("下载文件 - 文件不存在")
    void testGetObject_NotFound() throws Exception {
        String bucket = "test-bucket";
        String objectKey = "non-existent-file.txt";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .get();
        
        assertEquals(404, response.getStatus());
        
        String body = response.readEntity(String.class);
        ErrorResponse error = objectMapper.readValue(body, ErrorResponse.class);
        assertEquals("NoSuchKey", error.getCode());
        
        response.close();
    }
    
    @Test
    @Order(5)
    @DisplayName("列出文件 - 正常场景")
    void testListObjects_Success() throws Exception {
        String bucket = "test-bucket";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .request()
                .get();
        
        assertEquals(200, response.getStatus());
        
        String body = response.readEntity(String.class);
        ListObjectsResponse listResponse = objectMapper.readValue(body, ListObjectsResponse.class);
        
        assertEquals(bucket, listResponse.getBucket());
        assertNotNull(listResponse.getContents());
        assertTrue(listResponse.getContents().size() >= 2);
        
        response.close();
    }
    
    @Test
    @Order(6)
    @DisplayName("列出文件 - 前缀过滤")
    void testListObjects_WithPrefix() throws Exception {
        String bucket = "test-bucket";
        String prefix = "folder1/";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .queryParam("prefix", prefix)
                .request()
                .get();
        
        assertEquals(200, response.getStatus());
        
        String body = response.readEntity(String.class);
        ListObjectsResponse listResponse = objectMapper.readValue(body, ListObjectsResponse.class);
        
        assertEquals(prefix, listResponse.getPrefix());
        assertTrue(listResponse.getContents().stream()
                .allMatch(obj -> obj.getKey().startsWith(prefix)));
        
        response.close();
    }
    
    @Test
    @Order(7)
    @DisplayName("列出文件 - 分页")
    void testListObjects_Pagination() throws Exception {
        String bucket = "test-bucket";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .queryParam("limit", 1)
                .queryParam("offset", 0)
                .request()
                .get();
        
        assertEquals(200, response.getStatus());
        
        String body = response.readEntity(String.class);
        ListObjectsResponse listResponse = objectMapper.readValue(body, ListObjectsResponse.class);
        
        assertEquals(1, listResponse.getMaxKeys());
        assertEquals(1, listResponse.getContents().size());
        assertTrue(listResponse.isTruncated());
        
        response.close();
    }
    
    @Test
    @Order(8)
    @DisplayName("列出文件 - 桶不存在")
    void testListObjects_BucketNotFound() throws Exception {
        String bucket = "non-existent-bucket";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .request()
                .get();
        
        assertEquals(404, response.getStatus());
        
        String body = response.readEntity(String.class);
        ErrorResponse error = objectMapper.readValue(body, ErrorResponse.class);
        assertEquals("NoSuchBucket", error.getCode());
        
        response.close();
    }
    
    @Test
    @Order(9)
    @DisplayName("HEAD 请求 - 获取元数据")
    void testHeadObject_Success() {
        String bucket = "test-bucket";
        String objectKey = "test-file.txt";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .head();
        
        assertEquals(200, response.getStatus());
        assertNotNull(response.getHeaderString("Content-Type"));
        assertNotNull(response.getHeaderString("Content-Length"));
        assertNotNull(response.getHeaderString("ETag"));
        assertNotNull(response.getHeaderString("Last-Modified"));
        
        response.close();
    }
    
    @Test
    @Order(10)
    @DisplayName("删除文件 - 正常场景")
    void testDeleteObject_Success() {
        String bucket = "test-bucket";
        String objectKey = "test-file.txt";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .delete();
        
        assertEquals(200, response.getStatus());
        
        response.close();
        
        // 验证文件已删除
        Response getResponse = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .get();
        
        assertEquals(404, getResponse.getStatus());
        getResponse.close();
    }
    
    @Test
    @Order(11)
    @DisplayName("删除文件 - 文件不存在")
    void testDeleteObject_NotFound() throws Exception {
        String bucket = "test-bucket";
        String objectKey = "already-deleted-file.txt";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .delete();
        
        assertEquals(404, response.getStatus());
        
        String body = response.readEntity(String.class);
        ErrorResponse error = objectMapper.readValue(body, ErrorResponse.class);
        assertEquals("NoSuchKey", error.getCode());
        
        response.close();
    }
    
    @Test
    @Order(12)
    @DisplayName("上传文件 - 无效的桶名称")
    void testPutObject_InvalidBucketName() throws Exception {
        String bucket = "AB"; // 太短且包含大写
        String objectKey = "test.txt";
        String content = "test";
        
        Response response = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .put(Entity.entity(content, MediaType.TEXT_PLAIN));
        
        assertEquals(400, response.getStatus());
        
        String body = response.readEntity(String.class);
        ErrorResponse error = objectMapper.readValue(body, ErrorResponse.class);
        assertEquals("InvalidBucketName", error.getCode());
        
        response.close();
    }
    
    @Test
    @Order(13)
    @DisplayName("上传文件 - 覆盖已有文件")
    void testPutObject_Overwrite() {
        String bucket = "test-bucket";
        String objectKey = "overwrite-test.txt";
        
        // 第一次上传
        Response response1 = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .put(Entity.entity("Original content", MediaType.TEXT_PLAIN));
        assertEquals(200, response1.getStatus());
        response1.close();
        
        // 第二次上传（覆盖）
        Response response2 = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .put(Entity.entity("Updated content", MediaType.TEXT_PLAIN));
        assertEquals(200, response2.getStatus());
        response2.close();
        
        // 验证内容已更新
        Response getResponse = client.target(BASE_URL)
                .path(bucket)
                .path(objectKey)
                .request()
                .get();
        
        assertEquals(200, getResponse.getStatus());
        String content = getResponse.readEntity(String.class);
        assertEquals("Updated content", content);
        getResponse.close();
    }
}
