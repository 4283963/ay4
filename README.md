# 工程起重机钢结构疲劳寿命预测计算引擎

基于经典雨流计数法和Miner线性损伤理论的工程起重机钢结构疲劳寿命预测系统。

## 项目结构

```
fatigue-life-prediction/
├── fatigue-common/          # 公共模块：数据模型、工具类、常量定义
├── fatigue-core/            # 计算核心模块：雨流计数法、Miner线性损伤理论
├── fatigue-api/             # API模块：Spring Boot应用、REST API、任务调度
└── pom.xml                  # 父POM
```

## 核心功能

1. **雨流计数法（Rainflow Counting）** - ASTM标准实现，高效提取应力循环
2. **Miner线性损伤理论** - 疲劳损伤累积计算
3. **Goodman平均应力修正** - 考虑平均应力对疲劳寿命的影响
4. **并行计算** - 支持大规模数据（几十万行）的分片并行处理
5. **任务调度** - 异步任务队列，支持多任务并发执行
6. **H2数据库持久化** - 计算结果持久化存储

## API接口

### 1. 上传应力数据文件

```
POST /api/fatigue/upload
Content-Type: multipart/form-data

Parameters:
- craneId: 起重机ID
- sensorId: 传感器ID
- file: CSV文件（timestamp,stress格式）
- userId: 用户ID（可选）

Response:
{
  "success": true,
  "taskId": "uuid",
  "message": "Task submitted successfully",
  "fileName": "stress_data.csv",
  "fileSize": 1234567
}
```

### 2. 查询任务状态

```
GET /api/fatigue/task/{taskId}/status

Response:
{
  "success": true,
  "taskId": "uuid",
  "craneId": "CRANE-001",
  "sensorId": "SENSOR-001",
  "status": "COMPLETED",
  "progress": 100,
  "damageDegree": 0.0342,
  "remainingLifeYears": 28.25,
  "totalCycles": 15420,
  "calculationDurationMs": 2345
}
```

### 3. 获取计算结果

```
GET /api/fatigue/result/{taskId}
```

### 4. 查询起重机历史结果

```
GET /api/fatigue/results/crane/{craneId}
```

### 5. 查询队列状态

```
GET /api/fatigue/queue/stats
```

## CSV文件格式

### 应力数据文件
```csv
timestamp,stress
1620000000000,45.23
1620000001000,52.87
1620000002000,61.45
...
```

- timestamp: 毫秒级时间戳
- stress: 应力值（MPa）

### 气温脆性系数表（可选）
```csv
month,temperature_celsius,brittleness_factor
1,-10,1.25
2,-5,1.18
3,3,1.08
4,12,1.02
5,20,0.98
6,26,0.94
7,30,0.92
8,28,0.93
9,22,0.96
10,13,1.02
11,4,1.08
12,-5,1.18
```

- month: 月份（1-12）
- temperature_celsius: 该月平均气温（℃）
- brittleness_factor: 脆性系数（>1表示脆性增加，<1表示韧性增加）

**说明**：
- 冬季低温时脆性系数 > 1.0 → 应力被放大 → 损伤增加
- 夏季高温时脆性系数 < 1.0 → 应力被缩小 → 损伤减少

### 生成测试数据快速开始

### 编译项目

```bash
mvn clean install
```

### 运行API服务

```bash
cd fatigue-api
mvn spring-boot:run
```

### 访问H2控制台

```
URL: http://localhost:8080/api/h2-console
JDBC URL: jdbc:h2:file:./data/fatigue_db
Username: admin
Password: admin
```

### 生成测试数据

```bash
cd fatigue-api
mvn exec:java -Dexec.mainClass="com.crane.fatigue.api.util.TestDataGenerator"
```

## 疲劳寿命计算原理

### 1. 雨流计数法
- 提取应力时间序列中的峰谷值
- 识别完整循环和半循环
- 输出应力范围、平均应力和循环计数

### 2. Miner线性损伤准则
```
D = Σ(ni / Ni)
```
- D: 总损伤度
- ni: 第i级应力的实际循环次数
- Ni: 第i级应力下的允许循环次数

### 3. S-N曲线
```
N = C / (Δσ^m)
```
- N: 疲劳寿命（循环次数）
- Δσ: 应力范围
- m: S-N曲线斜率
- C: 材料常数

### 4. 剩余寿命计算
```
剩余寿命（年）= (1 - D) / 年损伤率
```

## 配置参数

在 `application.yml` 中配置：

```yaml
fatigue:
  calculation:
    chunk-size: 100000          # 数据分片大小
    parallel-threads: 4          # 并行线程数
    min-stress-range: 1.0        # 最小应力范围（MPa）
    apply-mean-stress-correction: true
    annual-working-hours: 2000   # 年工作小时数
```

## 技术栈

- Java 11
- Spring Boot 2.7.x
- Spring Data JPA
- H2 Database
- Apache Commons CSV
- Maven

## 性能指标

- 10万行数据：约2-3秒
- 50万行数据：约8-12秒
- 100万行数据：约15-20秒

（基于4核CPU，具体取决于硬件配置）
