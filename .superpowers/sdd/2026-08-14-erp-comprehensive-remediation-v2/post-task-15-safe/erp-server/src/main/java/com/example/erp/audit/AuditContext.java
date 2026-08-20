package com.example.erp.audit;

public final class AuditContext {
    private static final ThreadLocal<State> STATE = ThreadLocal.withInitial(State::new);

    private AuditContext() {}

    public static void setTargetId(Long targetId) {
        STATE.get().targetId = targetId;
    }

    public static Long getTargetId() {
        return STATE.get().targetId;
    }

    public static void setAction(AuditAction action) {
        STATE.get().action = action;
    }

    public static AuditAction getAction() {
        return STATE.get().action;
    }

    public static void setFailure(String exceptionCategory, Integer businessCode) {
        State state = STATE.get();
        state.exceptionCategory = exceptionCategory;
        state.businessCode = businessCode;
    }

    static Failure getFailure() {
        State state = STATE.get();
        return new Failure(state.exceptionCategory, state.businessCode);
    }

    public static void clear() {
        STATE.remove();
    }

    record Failure(String exceptionCategory, Integer businessCode) {}

    private static final class State {
        private Long targetId;
        private AuditAction action;
        private String exceptionCategory;
        private Integer businessCode;
    }
}
