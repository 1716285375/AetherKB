# 分页功能

## 1. 功能说明

Common 模块提供了完整的分页功能，包括分页请求封装（`PageRequest`）和分页响应封装（`PageResponse`）。这些类用于标准化 API 接口的分页参数和响应格式，使分页功能更加规范和一致。

## 2. 核心代码

### 2.1 PageRequest 分页请求

```java
package com.aetherkb.common.dto;

import lombok.Data;

/**
 * 分页请求
 */
@Data
public class PageRequest {

    /**
     * 页码，从 1 开始
     */
    private Integer page = 1;

    /**
     * 每页大小
     */
    private Integer size = 10;

    /**
     * 排序字段
     */
    private String sortField;

    /**
     * 排序方向：asc 或 desc
     */
    private String sortOrder = "desc";

    /**
     * 获取偏移量
     */
    public Integer getOffset() {
        return (page - 1) * size;
    }
}
```

### 2.2 PageResponse 分页响应

```java
package com.aetherkb.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 分页响应
 *
 * @param <T> 数据类型
 */
@Data
public class PageResponse<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 数据列表
     */
    private List<T> list;

    /**
     * 总记录数
     */
    private Long total;

    /**
     * 页码
     */
    private Integer page;

    /**
     * 每页大小
     */
    private Integer size;

    /**
     * 总页数
     */
    private Integer pages;

    /**
     * 构造方法
     */
    public PageResponse(List<T> list, Long total, Integer page, Integer size) {
        this.list = list;
        this.total = total;
        this.page = page;
        this.size = size;
        this.pages = (int) Math.ceil((double) total / size);
    }

    /**
     * 静态工厂方法
     */
    public static <T> PageResponse<T> of(List<T> list, Long total) {
        return new PageResponse<>(list, total, 1, list.size());
    }

    public static <T> PageResponse<T> of(List<T> list, Long total, Integer page, Integer size) {
        return new PageResponse<>(list, total, page, size);
    }
}
```

## 3. 字段说明

### 3.1 PageRequest 字段

| 字段名 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| `page` | Integer | 1 | 页码，从 1 开始 |
| `size` | Integer | 10 | 每页大小 |
| `sortField` | String | null | 排序字段 |
| `sortOrder` | String | "desc" | 排序方向，可选值：asc、desc |

### 3.2 PageResponse 字段

| 字段名 | 类型 | 说明 |
|--------|------|------|
| `list` | List<T> | 数据列表 |
| `total` | Long | 总记录数 |
| `page` | Integer | 页码 |
| `size` | Integer | 每页大小 |
| `pages` | Integer | 总页数 |

## 4. 方法说明

### 4.1 PageRequest 方法

| 方法名 | 返回值 | 说明 |
|--------|--------|------|
| `getOffset()` | Integer | 获取数据库查询的偏移量，计算公式：(page - 1) * size |

### 4.2 PageResponse 方法

| 方法名 | 参数 | 返回值 | 说明 |
|--------|------|--------|------|
| 构造方法 | list: 数据列表<br>total: 总记录数<br>page: 页码<br>size: 每页大小 | PageResponse<T> | 创建分页响应对象 |
| `of(List<T> list, Long total)` | list: 数据列表<br>total: 总记录数 | PageResponse<T> | 静态工厂方法，创建默认分页响应 |
| `of(List<T> list, Long total, Integer page, Integer size)` | list: 数据列表<br>total: 总记录数<br>page: 页码<br>size: 每页大小 | PageResponse<T> | 静态工厂方法，创建指定分页参数的响应 |

## 5. 使用示例

### 5.1 接收分页请求

#### Controller 层

```java
@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/list")
    public Result<PageResponse<User>> list(@RequestBody PageRequest request) {
        PageResponse<User> pageResponse = userService.list(request);
        return Result.success(pageResponse);
    }
}
```

#### Service 层

```java
@Service
public class UserService {

    @Autowired
    private UserMapper userMapper;

    public PageResponse<User> list(PageRequest request) {
        // 计算偏移量
        Integer offset = request.getOffset();
        Integer size = request.getSize();
        
        // 构建排序条件
        String orderBy = null;
        if (request.getSortField() != null) {
            orderBy = request.getSortField() + " " + request.getSortOrder();
        }
        
        // 查询数据
        List<User> users = userMapper.selectPage(offset, size, orderBy);
        Long total = userMapper.selectCount();
        
        // 构建分页响应
        return PageResponse.of(users, total, request.getPage(), request.getSize());
    }
}
```

### 5.2 前端请求示例

```javascript
// 基本分页请求
fetch('/api/users/list', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json'
  },
  body: JSON.stringify({
    page: 1,
    size: 10
  })
});

// 带排序的分页请求
fetch('/api/users/list', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json'
  },
  body: JSON.stringify({
    page: 1,
    size: 10,
    sortField: 'createdAt',
    sortOrder: 'desc'
  })
});
```

### 5.3 响应示例

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "list": [
      {
        "id": 1,
        "username": "admin",
        "email": "admin@example.com",
        "createdAt": "2026-04-01T00:00:00Z"
      },
      {
        "id": 2,
        "username": "user1",
        "email": "user1@example.com",
        "createdAt": "2026-03-31T00:00:00Z"
      }
    ],
    "total": 100,
    "page": 1,
    "size": 10,
    "pages": 10
  },
  "timestamp": 1714567890123,
  "requestId": null
}
```

## 6. 最佳实践

1. **统一使用**：所有需要分页的接口都应使用 PageRequest 和 PageResponse
2. **合理设置默认值**：使用默认的 page=1 和 size=10，避免参数缺失
3. **排序处理**：根据业务需求合理设置排序字段和方向
4. **数据库优化**：在 Service 层使用 getOffset() 方法计算偏移量，优化数据库查询
5. **参数校验**：对 page 和 size 参数进行合理性校验，避免无效请求

## 7. 代码优化建议

1. **增加参数校验**：在 PageRequest 中添加参数校验，确保 page 和 size 为正数
2. **支持多字段排序**：扩展 sortField 支持多个排序字段
3. **增加分页限制**：设置 size 的最大值，防止查询过多数据
4. **提供更多便捷方法**：增加更多静态工厂方法，简化使用
5. **集成 MyBatis-Plus**：如果使用 MyBatis-Plus，可以提供与 IPage 接口的转换方法

## 8. 总结

分页功能是 API 接口中常用的功能，Common 模块提供的 PageRequest 和 PageResponse 类为分页功能提供了标准化的实现。通过使用这些类，可以使分页参数和响应格式更加规范和一致，提高代码的可读性和可维护性。同时，这些类的设计也考虑了灵活性和扩展性，可以根据业务需求进行适当的调整和扩展。