# 推箱子 · Sokoban

[![License: MITNC-1.0](https://img.shields.io/badge/License-MITNC--1.0-red.svg)](https://github.com/the-shop/mitnc/blob/main/LICENSE)

纯 Java Swing 实现，无任何外部依赖，单文件即可运行。内置 6 个关卡，难度逐关递增。

## 运行

```bat
javac -encoding UTF-8 Sokoban.java
java Sokoban
```

## 操作

| 按键 | 作用 |
|---|---|
| 方向键 / `W` `A` `S` `D` | 移动 |
| `Z` | 撤销上一步 |
| `R` | 重开本关 |

## 关卡字符约定

地图以字符串数组硬编码在 `LEVELS` 常量中，改动后直接重新编译即可：

| 字符 | 含义 |
|---|---|
| `#` | 墙 |
| `空格` | 空地 |
| `@` | 玩家 |
| `+` | 玩家（站在目标点上） |
| `$` | 箱子 |
| `*` | 箱子（已在目标点上） |
| `.` | 目标点 |

## 关卡一览

| 关卡 | 考点 |
|---|---|
| 1 | 把单个箱子推到目标点 |
| 2 | 两个箱子分别向上推 |
| 3 | 拐弯路径 |
| 4 | 上下两个目标点 |
| 5 | 十字隔墙，箱子交叉换位 |
| 6 | 四箱对称布局 |
