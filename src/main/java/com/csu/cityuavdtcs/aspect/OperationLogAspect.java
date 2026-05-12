package com.csu.cityuavdtcs.aspect;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.service.SysOperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * 操作日志切面
 * 自动记录接口操作；如存在@OperationLog则按注解信息记录，否则按HTTP方法/路径自动推断
 */
@Aspect
@Component
public class OperationLogAspect {

    private final SysOperationLogService operationLogService;

    public OperationLogAspect(SysOperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @Around("within(com.csu.cityuavdtcs.controller..*)")
    public Object logAround(ProceedingJoinPoint joinPoint) throws Throwable {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return joinPoint.proceed();
        }

        HttpServletRequest request = attributes.getRequest();
        String uri = request.getRequestURI();
        if (uri == null || !uri.startsWith("/api/")) {
            return joinPoint.proceed();
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        OperationLog annotation = method.getAnnotation(OperationLog.class);

        Long userId = (Long) request.getAttribute("userId");
        String username = (String) request.getAttribute("username");

        if (userId == null) {
            return joinPoint.proceed();
        }

        String action = (annotation != null) ? annotation.action() : inferAction(request);
        String module = (annotation != null) ? annotation.module() : inferModule(request);
        Long targetId = extractTargetId(request);
        String targetType = (annotation != null) ? extractTargetType(annotation.module()) : module;

        Object result = null;
        try {
            result = joinPoint.proceed();

            // 只在操作成功时记录日志
            if (userId != null && username != null) {
                String description = buildDescription(annotation, action, module, request);
                operationLogService.log(
                    userId,
                    username,
                    action,
                    module,
                    description,
                    targetId,
                    targetType
                );
            }
        } catch (Exception e) {
            throw e;
        }

        return result;
    }

    /**
     * 从请求URI中提取目标ID
     */
    private Long extractTargetId(HttpServletRequest request) {
        String uri = request.getRequestURI();
        // 尝试从URI中提取ID，例如 /api/admin/aircraft/123
        String[] parts = uri.split("/");
        for (String part : parts) {
            if (part.matches("\\d+")) {
                return Long.parseLong(part);
            }
        }
        return null;
    }

    /**
     * 根据模块确定目标类型
     */
    private String extractTargetType(String module) {
        return module;
    }

    /**
     * 构建操作描述
     */
    private String buildDescription(OperationLog annotation, String action, String module, HttpServletRequest request) {
        if (annotation != null && annotation.description() != null && !annotation.description().isEmpty()) {
            return annotation.description();
        }

        String approveStatus = request.getParameter("status");
        String statusInfo = "";
        if ("APPROVE".equals(action) && approveStatus != null) {
            if ("APPROVED".equals(approveStatus)) statusInfo = " - 审批通过";
            else if ("REJECTED".equals(approveStatus)) statusInfo = " - 审批拒绝";
            else statusInfo = " - 审批状态: " + approveStatus;
        } else if ("REJECT".equals(action)) {
            statusInfo = " - 拒绝审批";
        }

        switch (action) {
            case "QUERY":
                return "查询了" + getModuleLabel(module);
            case "CREATE":
                return "创建了" + getModuleLabel(module);
            case "UPDATE":
                return "更新了" + getModuleLabel(module);
            case "DELETE":
                return "删除了" + getModuleLabel(module);
            case "SUBMIT":
                return "提交了" + getModuleLabel(module);
            case "APPROVE":
                return "审批了" + getModuleLabel(module) + statusInfo;
            case "REJECT":
                return "拒绝了" + getModuleLabel(module);
            default:
                return action + " " + module;
        }
    }

    private String getModuleLabel(String module) {
        switch (module) {
            case "TASK":
                return "任务";
            case "AIRCRAFT":
                return "飞行器";
            case "AIRSPACE":
                return "空域";
            case "AIRWAY":
                return "航线";
            case "LANDING_POINT":
                return "起降地";
            case "AIRSPACE_APPLICATION":
                return "空域申请";
            case "AUTO_WARNING":
                return "自动预警";
            case "COMMUNITY":
                return "社区";
            case "IDENTITY":
                return "身份库";
            case "USER":
                return "用户";
            case "NOTIFICATION":
                return "通知";
            case "NEWS":
                return "新闻";
            case "POLICY":
                return "政策";
            default:
                return module;
        }
    }

    private String inferAction(HttpServletRequest request) {
        String m = request.getMethod();
        if (m == null) return "UNKNOWN";
        switch (m.toUpperCase(Locale.ROOT)) {
            case "GET":
                return "QUERY";
            case "POST":
                return "CREATE";
            case "PUT":
            case "PATCH":
                return "UPDATE";
            case "DELETE":
                return "DELETE";
            default:
                return m.toUpperCase(Locale.ROOT);
        }
    }

    private String inferModule(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null) return "UNKNOWN";
        String[] parts = uri.split("/");
        if (parts.length < 3) return "UNKNOWN";
        String res = parts[2];
        switch (res) {
            case "tasks":
                return "TASK";
            case "aircraft":
                return "AIRCRAFT";
            case "airspace":
                return "AIRSPACE";
            case "airway":
                return "AIRWAY";
            case "landing-points":
                return "LANDING_POINT";
            case "airspace-applications":
                return "AIRSPACE_APPLICATION";
            case "auto-warnings":
                return "AUTO_WARNING";
            case "community":
                return "COMMUNITY";
            case "identity":
                return "IDENTITY";
            case "user":
                return "USER";
            case "notifications":
                return "NOTIFICATION";
            case "admin":
                return "ADMIN";
            default:
                return res.toUpperCase(Locale.ROOT).replace('-', '_');
        }
    }
}
