# user-service 数据库设计

## 核心表结构

### `sys_user` 表
| 字段名 | 数据类型 | 描述 |
|--------|----------|------|
| `id` | `BIGINT` | 用户ID |
| `username` | `VARCHAR(50)` | 用户名 |
| `password` | `VARCHAR(100)` | 密码（加密存储） |
| `nickname` | `VARCHAR(50)` | 昵称 |
| `email` | `VARCHAR(100)` | 邮箱 |
| `phone` | `VARCHAR(20)` | 手机号 |
| `status` | `INT` | 状态（0-禁用，1-启用） |
| `create_time` | `DATETIME` | 创建时间 |
| `update_time` | `DATETIME` | 更新时间 |
| `deleted` | `INT` | 逻辑删除（0-未删除，1-已删除） |

### `sys_role` 表
| 字段名 | 数据类型 | 描述 |
|--------|----------|------|
| `id` | `BIGINT` | 角色ID |
| `role_name` | `VARCHAR(50)` | 角色名称 |
| `role_code` | `VARCHAR(50)` | 角色编码 |
| `description` | `VARCHAR(200)` | 角色描述 |
| `create_time` | `DATETIME` | 创建时间 |
| `update_time` | `DATETIME` | 更新时间 |
| `deleted` | `INT` | 逻辑删除（0-未删除，1-已删除） |

### `sys_user_role` 表
| 字段名 | 数据类型 | 描述 |
|--------|----------|------|
| `id` | `BIGINT` | 主键ID |
| `user_id` | `BIGINT` | 用户ID |
| `role_id` | `BIGINT` | 角色ID |
| `create_time` | `DATETIME` | 创建时间 |

### `sys_permission` 表（可选）
| 字段名 | 数据类型 | 描述 |
|--------|----------|------|
| `id` | `BIGINT` | 权限ID |
| `permission_name` | `VARCHAR(50)` | 权限名称 |
| `permission_code` | `VARCHAR(50)` | 权限编码 |
| `description` | `VARCHAR(200)` | 权限描述 |
| `create_time` | `DATETIME` | 创建时间 |
| `update_time` | `DATETIME` | 更新时间 |
| `deleted` | `INT` | 逻辑删除（0-未删除，1-已删除） |

### `sys_role_permission` 表（可选）
| 字段名 | 数据类型 | 描述 |
|--------|----------|------|
| `id` | `BIGINT` | 主键ID |
| `role_id` | `BIGINT` | 角色ID |
| `permission_id` | `BIGINT` | 权限ID |
| `create_time` | `DATETIME` | 创建时间 |

## 数据关系

- **用户与角色**：多对多关系，通过 `sys_user_role` 表关联
- **角色与权限**：多对多关系，通过 `sys_role_permission` 表关联
- **用户与权限**：通过角色间接关联

## 索引设计

### `sys_user` 表索引
- `idx_username`：用户名索引，加速登录和用户查询
- `idx_email`：邮箱索引，加速邮箱查询
- `idx_phone`：手机号索引，加速手机号查询

### `sys_role` 表索引
- `idx_role_code`：角色编码索引，加速角色查询

### `sys_user_role` 表索引
- `idx_user_id`：用户ID索引，加速用户角色查询
- `idx_role_id`：角色ID索引，加速角色用户查询