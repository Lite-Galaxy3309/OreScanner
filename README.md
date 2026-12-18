# OreScanner — 矿石扫描器 (Paper 1.20.1)

右键使用时钟形态的矿石扫描器，扫描周围半径 **10 格**内所有矿石，把每种矿石的数量直接打在聊天栏。

## 安装

1. 把 `OreScanner-1.0.0.jar` 放进服务器的 `plugins/` 目录
2. 重启服务器（或 `/reload confirm`）
3. 首次启动会生成 `plugins/OreScanner/config.yml`

产物：`OreScanner/target/OreScanner-1.0.0.jar`（Java 17，`api-version: 1.20`）

## 合成配方

```
钻石   | 下界合金锭 | 钻石
红石   | 磁石       | 红石
钻石   | 下界合金锭 | 钻石
```

结果是一个名为「矿石扫描器」的时钟。物品带 PersistentDataContainer 标记，
所以改名、修复都不会让它退化成普通时钟；创造模式物品栏里不会出现，
只能通过合成或 `/orescanner give` 获得。

## 使用

| 操作 | 说明 |
| --- | --- |
| 右键（空手/任意方块上） | 扫描并输出结果 |
| 冷却中右键 | 提示剩余秒数，不重复扫描 |

输出示例：

```
矿石扫描 (10 格) - 37 个矿石方块
> Deepslate Diamond Ore x12
> Gold Ore x9
> Iron Ore x16
```

## 命令与权限

| 命令 | 说明 |
| --- | --- |
| `/orescanner reload`（别名 `/os`） | 重读 config.yml |
| `/orescanner give [玩家]` | 直接发放一个扫描器 |
| `/orescanner info` | 显示当前生效设置 |

权限：`orescanner.admin`（默认仅 OP）。

## config.yml 主要项

| 键 | 默认值 | 说明 |
| --- | --- | --- |
| `radius` | `10` | 扫描半径（格） |
| `sphere` | `true` | `true` 球形；`false` 立方体 |
| `max-blocks` | `60000` | 单次扫描方块数上限，防止误改半径卡主线程 |
| `cooldown-seconds` | `3` | 冷却秒数，`0` 关闭 |
| `scan-sound` | `BLOCK_BEACON_ACTIVATE` | 扫描音效 |
| `output` | `CHAT` | `CHAT` 或 `ACTION_BAR` |
| `ores` | 19 种矿石 | 参与统计的方块清单（不含刷怪笼的 `BARRIER`） |
| 其余 | — | 全部提示文本，支持 `&` 颜色码与 `%radius%`/`%total%`/`%count%`/`%material%` 占位符 |

## 实现要点

- **扫描只跑主线程**：读取的是实时方块状态，因此同步执行；半径 10 的球形约 4169 个方块，
  单次开销可忽略。`max-blocks` 是防止配置被改成半径 64 时的保险丝。
- **不重复触发**：只处理 `EquipmentSlot.HAND`，否则双手会各触发一次事件，结果翻倍。
- **时钟不转**：`setUseItemInHand(DENY)` 阻止了原版时钟拨动表盘的行为。
- **冷却两处记录**：Bukkit 自带的物品冷却（物品栏灰色遮罩）+ 一张用于显示剩余秒数的表，
  玩家退出时清理。
- **合成结果带标记**：`ScannerRecipe#getResult()` 被重写，而不是依赖 `setResult()` 的记录字段，
  这样合成出来的时钟一定带扫描器标记。

## 重新构建

```
build-orescanner.cmd
```

脚本固定 `JAVA_HOME=C:\Program Files\Java\jdk-17` 并把 Maven 本地仓库指向工作区的 `.m2repo`
（沙箱环境下 `%USERPROFILE%\.m2` 不可写）。
