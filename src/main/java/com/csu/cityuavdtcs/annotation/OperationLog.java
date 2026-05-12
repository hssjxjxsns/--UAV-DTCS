package com.csu.cityuavdtcs.annotation;

import java.lang.annotation.*;

/**
 * 操作日志注解
 * 用于标记需要记录操作日志的方法
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationLog {
    /**
     * 操作类型: CREATE, UPDATE, DELETE, SUBMIT, APPROVE, REJECT, LOGIN, LOGOUT等
     */
    String action() default "";

    /**
     * 模块: TASK, AIRCRAFT, AIRSPACE, USER, SYSTEM等
     */
    String module() default "";

    /**
     * 操作描述
     */
    String description() default "";
}
