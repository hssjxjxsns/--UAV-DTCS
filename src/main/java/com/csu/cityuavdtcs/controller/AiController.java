package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.service.AiAssistantService;
import com.csu.cityuavdtcs.service.AiService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 助手控制器
 * 提供用户端和管理员端的AI对话、智能分析接口
 * 支持 MCP (Function Calling) 实现特定方向回复
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    @Autowired
    private AiService aiService;

    @Autowired
    private AiAssistantService assistantService;

    // ============ 用户端AI接口 ============

    /**
     * 用户端AI对话
     * 支持MCP函数调用：天气查询、飞行器查询、空域查询、禁飞区查询、历史任务查询、政策查询
     */
    @PostMapping("/user/chat")
    @SuppressWarnings("unchecked")
    public ResponseEntity<Map<String, Object>> userChat(@RequestBody Map<String, Object> request,
                                                        HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        String message = (String) request.get("message");
        if (message == null || message.trim().isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "请输入消息");
            return ResponseEntity.ok(result);
        }

        List<Map<String, String>> history = (List<Map<String, String>>) request.get("history");
        String response = assistantService.userChat(userId, message, history);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("response", response);
        return ResponseEntity.ok(result);
    }

    /**
     * 用户端飞行条件综合评估
     * 结合天气、历史数据、政策因素判断是否适合飞行
     */
    @PostMapping("/user/evaluate-flight")
    public ResponseEntity<Map<String, Object>> evaluateFlight(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        String response = assistantService.evaluateFlightCondition(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("response", response);
        return ResponseEntity.ok(result);
    }

    /**
     * 用户端飞行计划咨询
     * 根据用户需求推荐飞行参数，支持一键创建飞行计划
     */
    @PostMapping("/user/consult-plan")
    public ResponseEntity<Map<String, Object>> consultPlan(@RequestBody Map<String, String> request,
                                                            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        String requirement = request.get("requirement");
        if (requirement == null || requirement.trim().isEmpty()) {
            requirement = "通用飞行计划咨询";
        }

        String response = assistantService.consultFlightPlan(userId, requirement);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("response", response);
        return ResponseEntity.ok(result);
    }

    // ============ 管理员端AI接口 ============

    /**
     * 管理员端AI对话
     * 支持MCP函数调用：待审批任务、待审批飞行器、实时位置、判定策略、预警、并发统计
     */
    @PostMapping("/admin/chat")
    @SuppressWarnings("unchecked")
    public ResponseEntity<Map<String, Object>> adminChat(@RequestBody Map<String, Object> request,
                                                          HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        String message = (String) request.get("message");
        if (message == null || message.trim().isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "请输入消息");
            return ResponseEntity.ok(result);
        }

        List<Map<String, String>> history = (List<Map<String, String>>) request.get("history");
        String response = assistantService.adminChat(userId, message, history);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("response", response);
        return ResponseEntity.ok(result);
    }

    /**
     * 智能任务审批评估
     * 基于admin_auto_judge_config策略 + ML风险评估
     */
    @PostMapping("/admin/evaluate-task/{taskId}")
    public ResponseEntity<Map<String, Object>> evaluateTask(@PathVariable Long taskId,
                                                             HttpServletRequest httpRequest) {
        Long adminId = (Long) httpRequest.getAttribute("userId");
        String response = assistantService.evaluateTaskApproval(taskId, adminId);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("response", response);
        return ResponseEntity.ok(result);
    }

    /**
     * 智能飞行器准入审核
     * 自动核验资质，对异常情况做相似度比对
     */
    @PostMapping("/admin/evaluate-aircraft/{aircraftId}")
    public ResponseEntity<Map<String, Object>> evaluateAircraft(@PathVariable Long aircraftId,
                                                                 HttpServletRequest httpRequest) {
        Long adminId = (Long) httpRequest.getAttribute("userId");
        String response = assistantService.evaluateAircraftApproval(aircraftId, adminId);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("response", response);
        return ResponseEntity.ok(result);
    }

    /**
     * 冲突预测与解脱建议
     * 多维冲突推理：实时位置+速度+风向+任务优先级，预测未来5-15分钟冲突
     */
    @PostMapping("/admin/predict-conflicts")
    public ResponseEntity<Map<String, Object>> predictConflicts(@RequestBody Map<String, Object> request) {
        Double lat = Double.parseDouble(request.get("lat").toString());
        Double lng = Double.parseDouble(request.get("lng").toString());
        Double radiusKm = request.get("radiusKm") != null ? Double.parseDouble(request.get("radiusKm").toString()) : 5.0;
        String startTime = request.get("startTime").toString();
        String endTime = request.get("endTime").toString();

        String response = assistantService.predictConflicts(lat, lng, radiusKm, startTime, endTime);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("response", response);
        return ResponseEntity.ok(result);
    }

    /**
     * 并发容量动态调整建议
     * 基于历史数据和实时网格密度，动态调整并发策略
     */
    @PostMapping("/admin/suggest-capacity")
    public ResponseEntity<Map<String, Object>> suggestCapacity(@RequestBody Map<String, String> request) {
        String region = request.get("region");
        String response = assistantService.suggestConcurrentCapacity(region);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("response", response);
        return ResponseEntity.ok(result);
    }

    // ============ 通用AI接口 (DeepSeek) ============

    /**
     * 简单对话接口 (DeepSeek)
     */
    @PostMapping("/chat")
    public ResponseEntity<Map<String, String>> chat(@RequestBody Map<String, String> request) {
        String message = request.get("message");
        String response = aiService.chat(message);

        Map<String, String> result = new HashMap<>();
        result.put("message", message);
        result.put("response", response);
        return ResponseEntity.ok(result);
    }

    /**
     * 带系统提示的对话接口 (DeepSeek)
     */
    @PostMapping("/chat-with-system")
    public ResponseEntity<Map<String, String>> chatWithSystem(@RequestBody Map<String, String> request) {
        String systemPrompt = request.get("systemPrompt");
        String userMessage = request.get("message");
        String response = aiService.chatWithSystemPrompt(systemPrompt, userMessage);

        Map<String, String> result = new HashMap<>();
        result.put("message", userMessage);
        result.put("response", response);
        return ResponseEntity.ok(result);
    }

    /**
     * 测试接口
     */
    @GetMapping("/test")
    public ResponseEntity<Map<String, String>> test() {
        String testMessage = "你好，请介绍一下你自己。";
        String response = aiService.chat(testMessage);

        Map<String, String> result = new HashMap<>();
        result.put("test", "success");
        result.put("response", response);
        return ResponseEntity.ok(result);
    }
}
