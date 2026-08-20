### Task 1: 建立共享响应 VO 与映射边界

**Files:**
- Create: `erp-server/src/main/java/com/example/erp/common/vo/LookupOptionVO.java`
- Create: `erp-server/src/main/java/com/example/erp/common/vo/DictionaryOptionVO.java`
- Create: `erp-server/src/main/java/com/example/erp/common/vo/PageVOMapper.java`
- Create: `erp-server/src/test/java/com/example/erp/contract/ResponseExposureIntegrationTest.java`
- Modify: `erp-web/src/types/common.ts`
- Create: `erp-web/src/types/domain.ts`

**Interfaces:**

```java
public record LookupOptionVO(Long value, String label, String code, boolean disabled) {}
public record DictionaryOptionVO(String value, String label) {}

public final class PageVOMapper {
    public static <S, T> PageResult<T> map(PageResult<S> source, Function<S, T> mapper);
}
```

```ts
export interface LookupOption {
  value: number
  label: string
  code: string
  disabled: boolean
}

export interface DictionaryOption {
  value: string
  label: string
}
```

- [ ] **Step 1: 写分页映射失败测试**

在 `ResponseExposureIntegrationTest` 添加测试，构造 `PageResult<Source>`，映射后断言 `total/page/pageSize` 不变、records 类型改变且顺序不变。

```java
assertThat(mapped.total()).isEqualTo(source.total());
assertThat(mapped.page()).isEqualTo(source.page());
assertThat(mapped.pageSize()).isEqualTo(source.pageSize());
assertThat(mapped.records()).extracting(Target::id).containsExactly(2L, 1L);
```

- [ ] **Step 2: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=ResponseExposureIntegrationTest test
```

Expected: FAIL，原因是 `PageVOMapper` 和 VO 尚不存在。

- [ ] **Step 3: 实现共享 VO 和分页映射**

`PageVOMapper.map` 必须创建新 records 列表，不修改 source；不得使用反射或 `ObjectMapper.convertValue` 作为领域响应映射器。

- [ ] **Step 4: 增加前端稳定类型**

在 `domain.ts` 定义所有业务页共享的基础类型：

```ts
export interface AuditedRecord {
  id: number
  createdAt: string
  updatedAt: string
}

export type ActiveStatus = 'ACTIVE' | 'DISABLED'
export type Money = number
```

- [ ] **Step 5: 验证共享契约**

```powershell
cd erp-server
mvn -Dtest=ResponseExposureIntegrationTest test
cd ../erp-web
npx vue-tsc -b --pretty false
```

Expected: PASS；共享 VO 不包含业务模块字段，前端类型无循环依赖。


