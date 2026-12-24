# 词表（wordlists）

Release 附带的 7 套词表，统一使用 **UTF-8 纯文本、Tab 分隔**（`单词\t释义`）。App 内「词库导入」直接选择即可。

## 7 套词表

| 文件 | 覆盖范围 | 约词量 |
| --- | --- | --- |
| primary.txt | 小学 | 800 |
| junior.txt | 初中 | 1500 |
| senior.txt | 高中 | 3500 |
| cet4.txt | 大学四级 | 4500 |
| cet6.txt | 大学六级 | 6000 |
| kaoyan.txt | 考研 | 7000 |
| gre.txt | GRE | 8000 |

> 词表较大，随 GitHub Releases 打包下载（APK 保持精简，内置 848 核心词兜底）。当前仓库内为格式示例与生成脚本，完整词表见 Releases。

## 格式规范

每行一个词条，三种分隔均可被 App 解析（按优先级）：

1. Tab：`apple	苹果`
2. 两个以上空格：`apple  苹果`
3. 中英粘连：`apple苹果`

规则：忽略 `#` 注释行与空行；行首序号（`1.`、`①` 等）自动剥除；非英文开头的行忽略；重复词条去重（保留第一个）；每行释义最长 200 字符。

## 规范化脚本

`normalize.py`：把任意格式词表整理成规范格式（剥序号、解析三种分隔、去重、按字母排序）。

```bash
python3 normalize.py raw.txt -o out.txt
python3 normalize.py raw1.txt raw2.txt -o merged.txt   # 多文件合并
```

## 在 App 里用

1. 设置 → 词库导入 → 选择词表文件（或复制文本用剪贴板整理）。
2. 导入后与内置词库合并，拦截页随机抽取。
3. 拦截页档位 2 抽 3 个单词、档位 3 抽 10 个单词。

> PDF 不支持：请先转成 txt 再导入（推荐 `pdftotext`）。xlsx 支持规划在 v2。