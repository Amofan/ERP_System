# Task 1 review package

## Existing file diff: erp-web/src/types/common.ts

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-1\common.ts', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'erp-web\src\types\common.ts', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-1\\common.ts" "b/erp-web\\src\\types\\common.ts"
index 649bf57..593514d 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-1\\common.ts"
+++ "b/erp-web\\src\\types\\common.ts"
@@ -11,6 +11,18 @@ export interface PageResult<T> {
   records: T[]
 }
 
+export interface LookupOption {
+  value: number
+  label: string
+  code: string
+  disabled: boolean
+}
+
+export interface DictionaryOption {
+  value: string
+  label: string
+}
+
 export interface PageQuery {
   page: number
   pageSize: number
```

## New file: erp-server\src\main\java\com\example\erp\common\vo\LookupOptionVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\common\vo\LookupOptionVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\common\\vo\\LookupOptionVO.java"
index e69de29..0e8e6e9 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\common\\vo\\LookupOptionVO.java"
@@ -0,0 +1,3 @@
+package com.example.erp.common.vo;
+
+public record LookupOptionVO(Long value, String label, String code, boolean disabled) {}
```

## New file: erp-server\src\main\java\com\example\erp\common\vo\DictionaryOptionVO.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\common\vo\DictionaryOptionVO.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\common\\vo\\DictionaryOptionVO.java"
index e69de29..918dfce 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\common\\vo\\DictionaryOptionVO.java"
@@ -0,0 +1,3 @@
+package com.example.erp.common.vo;
+
+public record DictionaryOptionVO(String value, String label) {}
```

## New file: erp-server\src\main\java\com\example\erp\common\vo\PageVOMapper.java

```diff
warning: in the working copy of 'erp-server\src\main\java\com\example\erp\common\vo\PageVOMapper.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\main\\java\\com\\example\\erp\\common\\vo\\PageVOMapper.java"
index e69de29..cf64584 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\main\\java\\com\\example\\erp\\common\\vo\\PageVOMapper.java"
@@ -0,0 +1,18 @@
+package com.example.erp.common.vo;
+
+import com.example.erp.common.PageResult;
+
+import java.util.function.Function;
+
+public final class PageVOMapper {
+    private PageVOMapper() {}
+
+    public static <S, T> PageResult<T> map(PageResult<S> source, Function<S, T> mapper) {
+        return PageResult.of(
+            source.total(),
+            source.records().stream().map(mapper).toList(),
+            source.page(),
+            source.pageSize()
+        );
+    }
+}
```

## New file: erp-server\src\test\java\com\example\erp\contract\ResponseExposureIntegrationTest.java

```diff
warning: in the working copy of 'erp-server\src\test\java\com\example\erp\contract\ResponseExposureIntegrationTest.java', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-server\\src\\test\\java\\com\\example\\erp\\contract\\ResponseExposureIntegrationTest.java"
index e69de29..f4fc8df 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-server\\src\\test\\java\\com\\example\\erp\\contract\\ResponseExposureIntegrationTest.java"
@@ -0,0 +1,54 @@
+package com.example.erp.contract;
+
+import com.example.erp.common.PageResult;
+import com.example.erp.common.vo.DictionaryOptionVO;
+import com.example.erp.common.vo.LookupOptionVO;
+import com.example.erp.common.vo.PageVOMapper;
+import org.junit.jupiter.api.Test;
+
+import java.util.List;
+
+import static org.assertj.core.api.Assertions.assertThat;
+
+class ResponseExposureIntegrationTest {
+
+    @Test
+    void pageMapperPreservesMetadataAndRecordOrder() {
+        PageResult<Source> source = PageResult.of(
+            25,
+            List.of(new Source(2L, "second"), new Source(1L, "first")),
+            3,
+            10
+        );
+
+        PageResult<Target> mapped = PageVOMapper.map(source, item -> new Target(item.id()));
+
+        assertThat(mapped.total()).isEqualTo(source.total());
+        assertThat(mapped.page()).isEqualTo(source.page());
+        assertThat(mapped.pageSize()).isEqualTo(source.pageSize());
+        assertThat(mapped.records()).extracting(Target::id).containsExactly(2L, 1L);
+        assertThat(mapped.records()).isNotSameAs(source.records());
+    }
+
+    @Test
+    void lookupOptionExposesStableFields() {
+        LookupOptionVO option = new LookupOptionVO(7L, "启用客户", "C0007", false);
+
+        assertThat(option.value()).isEqualTo(7L);
+        assertThat(option.label()).isEqualTo("启用客户");
+        assertThat(option.code()).isEqualTo("C0007");
+        assertThat(option.disabled()).isFalse();
+    }
+
+    @Test
+    void dictionaryOptionExposesStableFields() {
+        DictionaryOptionVO option = new DictionaryOptionVO("ACTIVE", "启用");
+
+        assertThat(option.value()).isEqualTo("ACTIVE");
+        assertThat(option.label()).isEqualTo("启用");
+    }
+
+    private record Source(Long id, String name) {}
+
+    private record Target(Long id) {}
+}
```

## New file: erp-web\src\types\domain.ts

```diff
warning: in the working copy of 'erp-web\src\types\domain.ts', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file" "b/erp-web\\src\\types\\domain.ts"
index e69de29..8fe738d 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\empty-file"
+++ "b/erp-web\\src\\types\\domain.ts"
@@ -0,0 +1,8 @@
+export interface AuditedRecord {
+  id: number
+  createdAt: string
+  updatedAt: string
+}
+
+export type ActiveStatus = 'ACTIVE' | 'DISABLED'
+export type Money = number
```
