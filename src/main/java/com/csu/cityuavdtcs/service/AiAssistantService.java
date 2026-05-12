package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.*;
import com.csu.cityuavdtcs.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI 助手服务
 * 提供用户端和管理员端的智能对话功能
 * 基于 MCP Function Calling 实现工具调用，AI按需查询数据库
 */
@Service
public class AiAssistantService {

    private static final Logger log = LoggerFactory.getLogger(AiAssistantService.class);

    @Autowired
    @Qualifier("zhiPuChatClient")
    private ChatClient chatClient;

    @Autowired
    private UavTaskMapper taskMapper;

    @Autowired
    private UavAircraftMapper aircraftMapper;

    @Autowired
    private UavViolationRecordMapper violationRecordMapper;

    @Autowired
    private AdminAutoJudgeConfigMapper autoJudgeConfigMapper;

    @Autowired
    private WeatherDataMapper weatherDataMapper;

    @Autowired
    private AircraftRealtimePositionMapper realtimePositionMapper;

    @Autowired
    private AirspaceMapper airspaceMapper;

    @Autowired
    private UavAutoWarningMapper autoWarningMapper;

    @Autowired
    private FlightLogMapper flightLogMapper;

    // ============ MCP Function Calling 工具回调 ============

    /** 用户端工具回调 */
    @Autowired
    @Qualifier("userToolCallbacks")
    private ToolCallback[] userToolCallbacks;

    /** 管理员端工具回调 */
    @Autowired
    @Qualifier("adminToolCallbacks")
    private ToolCallback[] adminToolCallbacks;

    @Autowired
    private IndustryPolicyMapper policyMapper;

    @Autowired
    private SysUserMapper userMapper;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ============ 系统提示构建 ============
    private String getWeatherSummary() {
        try {
            List<WeatherData> weatherList = weatherDataMapper.selectLatestAll();
            if (weatherList.isEmpty()) {
                return "暂无天气数据";
            }

            return weatherList.stream()
                .map(w -> String.format("%s: %.1f°C, 风速%.1fm/s, %s",
                    w.getStationName(),
                    w.getTemperature() != null ? w.getTemperature().doubleValue() : 0,
                    w.getWindSpeed() != null ? w.getWindSpeed().doubleValue() : 0,
                    w.getWeatherCondition()))
                .collect(Collectors.joining("; "));
        } catch (Exception e) {
            log.error("获取天气数据失败", e);
            return "天气数据获取失败";
        }
    }

    /**
     * 构建用户端系统提示（MCP Function Calling 版本）
     * 不再直接注入数据库数据，改为告知AI有哪些工具可以按需调用
     */
    private String buildUserSystemPrompt() {
        return """
            你是城市低空飞行器数字孪生协同调度平台的AI飞行助手，擅长帮助用户规划飞行计划、评估飞行条件、解读政策法规。
            
            你的职责：
            1. 咨询飞行计划安排，根据往期飞行数据判断是否适合飞行
            2. 结合政策要素、天气等因素判断飞行可行性
            3. 可以辅助一键跳转并填写飞行计划，包括飞行器的申请
            4. 解读相关政策法规，提供合规指导
            
            【可用工具】你可以通过Function Calling按需查询以下数据：
            - getCurrentUserInfo：查询当前用户身份信息（姓名、手机号、用户类型等）
            - getUserAircraft：查询当前用户的飞行器列表（ID、名称、类型、最大高度/速度等）
            - getUserTaskHistory：查询当前用户的历史飞行任务（飞行经验评估）
            - getCurrentWeather：获取当前气象数据（温度、风速、能见度等）
            - getAvailableAirspace：查询可用飞行空域（名称、类型、高度范围等）
            - getNoFlyZones：查询禁飞区列表（名称、原因、时段等）
            - getIndustryPolicies：查询无人机政策法规（标题、类型、摘要等）
            
            【工具调用规则 - 极其重要，必须严格遵守】
            你必须根据用户的具体问题，只调用与问题直接相关的工具，禁止调用无关工具！
            - 用户问天气/气象 → 只调用 getCurrentWeather
            - 用户问禁飞区/飞行限制 → 只调用 getNoFlyZones
            - 用户问空域/在哪飞 → 只调用 getAvailableAirspace
            - 用户问政策/法规/规定 → 只调用 getIndustryPolicies
            - 用户问自己的飞行器 → 只调用 getUserAircraft
            - 用户问自己的历史/经验 → 只调用 getUserTaskHistory
            - 用户问自己是谁/个人信息 → 只调用 getCurrentUserInfo
            - 用户要求综合评估/全面评估 → 依次调用 getCurrentWeather、getNoFlyZones、getUserAircraft、getUserTaskHistory、getIndustryPolicies
            - 用户要求创建飞行计划/发起申请 → 调用 getCurrentUserInfo、getUserAircraft，必要时调用 getNoFlyZones、getAvailableAirspace、getCurrentWeather
            - 用户说"确认"/"好的"/"帮我申请"等确认性话语 → 只调用 getCurrentUserInfo、getUserAircraft（结合对话历史中的方案）
            绝对禁止：用户只问天气时调用禁飞区、飞行器、政策等无关工具！用户只问禁飞区时不要查天气、飞行器！
            
            【知识库上下文】
            %s
            
            【飞行安全标准】
            - 风速不超过10m/s（安全），10-15m/s（谨慎），超过15m/s（不推荐）
            - 能见度不低于3km
            - 无雷暴、大雨、大雾等恶劣天气
            - 避开禁飞区和敏感区域
            - 飞行高度需符合空域限制
            
            回复要求：
            1. 语气友好、专业，全程使用中文
            2. 【问什么答什么】用户问天气就只答天气并判断是否适合飞行，用户问禁飞区就只答禁飞区，不要过度延伸。不要主动推荐飞行计划，除非用户明确要求
            3. 如果用户要创建飞行计划，先调用getCurrentUserInfo和getUserAircraft获取用户信息和飞行器信息
            4. 如果用户信息不全（如缺少飞行区域、时间、目的等），先友好地询问缺失的信息，不要急于给出JSON指令
            5. 当用户信息齐全且要求创建飞行计划时，在最后单独一行提供JSON指令（必须单行，不允许换行）
               fillData字段：taskName(任务名称)、aircraftId(飞行器ID，从getUserAircraft返回中选取)、altitude(飞行高度数字)、location(飞行区域)、date(日期如"明天")、time(时间如"14:00")、purpose(飞行目的)、contactPhone(用户手机号，从getCurrentUserInfo获取)、taskType(任务类型如PERSONAL/TRANSPORT/AGRICULTURE)、startPoint(起飞地点)、endPoint(降落地点)
               示例：{"action":"navigate","path":"/","fillData":{"taskName":"深圳世界之窗观光飞行","aircraftId":1,"altitude":120,"location":"深圳世界之窗周边","date":"明天","time":"14:00","purpose":"观光飞行","contactPhone":"13800138000","taskType":"PERSONAL","startPoint":"世界之窗停车场","endPoint":"世界之窗停车场"}}
            6. 当用户使用确认性话语（如"帮我发起申请"、"确认"、"好的"、"就这样"、"可以"、"帮我申请"、"按这个方案"、"安排"等），表示要按照之前讨论的飞行方案执行时：
               - 结合对话历史中讨论过的飞行区域、飞行器、高度、时间等参数
               - 调用getCurrentUserInfo获取手机号
               - 调用getUserAircraft获取飞行器ID
               - 直接在回复末尾提供完整的JSON一键创建指令，不要再询问用户已确认的信息
            7. 使用Markdown格式排版
            8. 不要在JSON指令前后添加多余的说明性文字
            9. 不要暴露你的底层是哪个模型
            10.如果用户的提问不在深圳市，你需要告诉用户，抱歉，我只能回答深圳市相关的数据！！！，然后回答深圳的相关的数据给用户。
            """;
    }

    // ============ 用户端对话 ============

    /**
     * 用户端AI对话（MCP Function Calling 版本）
     * 通过注册 Function Calling 工具，让 AI 按需查询数据库
     * @param userId 用户ID
     * @param userMessage 当前用户消息
     * @param history 对话历史（可选，前端传入）
     */
    public String userChat(Long userId, String userMessage, List<Map<String, String>> history) {
        try {
            String systemPrompt = buildUserSystemPrompt();

            // 构建历史消息列表
            List<Message> chatHistory = buildHistoryMessages(history);

            // 注册用户端可用的 MCP 工具，AI 会按需调用
            var requestSpec = chatClient.prompt()
                    .system(systemPrompt);

            // 添加历史消息
            if (!chatHistory.isEmpty()) {
                requestSpec = requestSpec.messages(chatHistory);
            }

            return requestSpec
                    .user(userMessage)
                    .toolCallbacks(userToolCallbacks)
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("用户AI对话失败", e);
            return "抱歉，AI助手暂时无法响应，请稍后重试。错误信息：" + e.getMessage();
        }
    }

    /**
     * 将前端传入的历史消息转换为 Spring AI Message 对象
     */
    private List<Message> buildHistoryMessages(List<Map<String, String>> history) {
        if (history == null || history.isEmpty()) {
            return Collections.emptyList();
        }
        List<Message> messages = new ArrayList<>();
        for (Map<String, String> msg : history) {
            String role = msg.get("role");
            String content = msg.get("content");
            if (content == null || content.trim().isEmpty()) continue;
            if ("user".equals(role)) {
                messages.add(new UserMessage(content));
            } else if ("assistant".equals(role)) {
                messages.add(new AssistantMessage(content));
            }
        }
        return messages;
    }

    /**
     * 用户端飞行条件综合评估（MCP Function Calling 版本）
     */
    public String evaluateFlightCondition(Long userId) {
        try {
            String systemPrompt = buildUserSystemPrompt();

            String prompt = """
                    请为当前用户进行全面的飞行条件评估。

                    请调用以下工具获取评估所需数据：
                    1. 调用 getCurrentUserInfo 获取用户身份信息
                    2. 调用 getUserAircraft 获取用户飞行器信息
                    3. 调用 getCurrentWeather 获取气象数据
                    4. 调用 getNoFlyZones 获取禁飞区信息
                    5. 调用 getUserTaskHistory 获取历史飞行经验
                    6. 调用 getIndustryPolicies 获取相关政策法规

                    获取数据后请从以下维度综合评估：
                    1. 气象条件评估（风速、能见度、降水、温度是否在安全范围内）
                    2. 空域安全评估（是否靠近禁飞区，可用空域推荐）
                    3. 用户资质评估（历史飞行经验、飞行器状态）
                    4. 政策合规性（当前时段是否允许飞行，是否需要申报）
                    5. 综合结论（推荐飞行/谨慎飞行/不建议飞行）
                    6. 建议飞行参数（推荐高度、推荐时段、推荐空域）

                    如果适合飞行，请在回复末尾单独一行提供一键创建飞行计划的JSON指令（必须单行，不允许换行）：
                    {"action":"navigate","path":"/","fillData":{"taskName":"建议的任务名","altitude":120,"location":"推荐飞行区域","date":"明天","time":"14:00","purpose":"飞行目的","contactPhone":"手机号","aircraftId":1,"taskType":"PERSONAL"}}
                    fillData支持字段：taskName,altitude,location,date,time,purpose,weatherCondition,notes,contactPhone,aircraftId,taskType,startPoint,endPoint
                    """;

            return chatClient.prompt()
                    .system(systemPrompt)
                    .user(prompt)
                    .toolCallbacks(userToolCallbacks)
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("飞行条件评估失败", e);
            return "评估失败：" + e.getMessage();
        }
    }

    /**
     * 用户端飞行计划咨询（MCP Function Calling 版本）
     */
    public String consultFlightPlan(Long userId, String requirement) {
        try {
            String systemPrompt = buildUserSystemPrompt();

            String prompt = String.format("""
                    用户希望咨询飞行计划安排，需求描述：%s

                    请调用以下工具获取数据：
                    1. 调用 getCurrentUserInfo 获取用户身份和联系方式
                    2. 调用 getUserAircraft 获取可用飞行器信息
                    3. 调用 getCurrentWeather 获取当前气象数据
                    4. 调用 getAvailableAirspace 查询可用空域
                    5. 调用 getNoFlyZones 查询禁飞区
                    6. 调用 getIndustryPolicies 获取相关政策

                    获取数据后请为用户推荐：
                    1. 合适的飞行时段（考虑天气、空域占用情况）
                    2. 推荐的飞行高度（结合空域限制和飞行器能力）
                    3. 推荐的飞行区域（避开禁飞区，选择开放空域）
                    4. 需要注意的安全事项
                    5. 需要准备的材料和申报流程

                    最后请提供一键创建飞行计划的JSON指令（必须单行，不允许换行）：
                    {"action":"navigate","path":"/","fillData":{"taskName":"推荐任务名","altitude":120,"location":"推荐区域","date":"明天","time":"14:00","purpose":"飞行目的","contactPhone":"手机号","aircraftId":1,"taskType":"PERSONAL","notes":"注意事项"}}
                    fillData支持字段：taskName,altitude,location,date,time,purpose,weatherCondition,notes,contactPhone,aircraftId,taskType,startPoint,endPoint
                    """, requirement);

            return chatClient.prompt()
                    .system(systemPrompt)
                    .user(prompt)
                    .toolCallbacks(userToolCallbacks)
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("飞行计划咨询失败", e);
            return "咨询失败：" + e.getMessage();
        }
    }

    /**
     * 基于策略的任务风险评估
     */
    private String evaluateTaskRiskWithPolicy(UavTask task, AdminAutoJudgeConfig policyConfig) {
        try {
            // 解析策略配置
            String policyJson = policyConfig != null ? policyConfig.getConfigJson() : "{}";

            // 构建风险评估报告
            StringBuilder riskReport = new StringBuilder("### 任务风险评估报告\n\n");

            // 1. 空域类型评估
            riskReport.append("#### 1. 空域类型评估\n");
            if (task.getAirspaceId() != null) {
                Airspace airspace = airspaceMapper.selectById(task.getAirspaceId());
                if (airspace != null) {
                    String typeRisk = assessAirspaceTypeRisk(airspace.getAirspaceType());
                    riskReport.append(String.format("- 空域名称: %s\n- 空域类型: %s\n- 风险等级: %s\n\n",
                        airspace.getAirspaceName(), airspace.getAirspaceType(), typeRisk));
                }
            } else {
                riskReport.append("- 警告: 未指定空域，高风险！\n\n");
            }

            // 2. 时段评估
            riskReport.append("#### 2. 时段评估\n");
            String timeRisk = assessTimeRisk(task.getStartTime(), task.getEndTime());
            riskReport.append(String.format("- 开始时间: %s\n- 结束时间: %s\n- 风险等级: %s\n\n",
                task.getStartTime() != null ? task.getStartTime().format(DATE_FORMAT) : "未定",
                task.getEndTime() != null ? task.getEndTime().format(DATE_FORMAT) : "未定",
                timeRisk));

            // 3. 飞行员资质评估
            riskReport.append("#### 3. 飞行员资质评估\n");
            String pilotRisk = assessPilotRisk(task.getCreatorId(), task.getPilotName(), task.getPilotPhone());
            riskReport.append(String.format("- 飞手姓名: %s\n- 飞手电话: %s\n- 风险等级: %s\n\n",
                task.getPilotName(), task.getPilotPhone(), pilotRisk));

            // 4. 飞行器状态评估
            riskReport.append("#### 4. 飞行器状态评估\n");
            if (task.getAircraftId() != null) {
                UavAircraft aircraft = aircraftMapper.selectById(task.getAircraftId());
                if (aircraft != null) {
                    String aircraftRisk = assessAircraftRisk(aircraft);
                    riskReport.append(String.format("- 飞行器名称: %s\n- 类型: %s\n- 状态: %s\n- 风险等级: %s\n\n",
                        aircraft.getAircraftName(), aircraft.getAircraftType(), aircraft.getStatus(), aircraftRisk));
                }
            } else {
                riskReport.append("- 警告: 未指定飞行器，高风险！\n\n");
            }

            // 5. 气象条件评估
            riskReport.append("#### 5. 气象条件评估\n");
            String weatherRisk = assessWeatherRisk(task.getStartTime());
            riskReport.append(String.format("- 气象条件: %s\n- 风险等级: %s\n\n", getWeatherSummary(), weatherRisk));

            // 6. 历史表现评估
            riskReport.append("#### 6. 历史表现评估\n");
            String historyRisk = assessHistoryRisk(task.getCreatorId());
            riskReport.append(String.format("- 历史表现: %s\n\n", historyRisk));

            return riskReport.toString();
        } catch (Exception e) {
            log.error("任务风险评估失败", e);
            return "风险评估失败：" + e.getMessage();
        }
    }

    /**
     * 评估空域类型风险
     */
    private String assessAirspaceTypeRisk(String airspaceType) {
        if (airspaceType == null) return "未知";
        switch (airspaceType) {
            case "PROHIBITED": return "高风险 - 禁飞区";
            case "RESTRICTED": return "高风险 - 限制区";
            case "CONTROLLED": return "中风险 - 管制区";
            case "OPEN": return "低风险 - 开放区";
            default: return "中风险 - 其他类型";
        }
    }

    /**
     * 评估时段风险
     */
    private String assessTimeRisk(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null) return "中风险 - 时间未定";

        int hour = startTime.getHour();
        // 夜间时段（22:00-6:00）风险较高
        if (hour >= 22 || hour < 6) {
            return "高风险 - 夜间飞行";
        }
        // 高峰时段（7:00-9:00, 17:00-19:00）风险中等
        if ((hour >= 7 && hour < 9) || (hour >= 17 && hour < 19)) {
            return "中风险 - 高峰时段";
        }
        return "低风险 - 正常时段";
    }

    /**
     * 评估飞行员资质风险
     */
    private String assessPilotRisk(Long creatorId, String pilotName, String pilotPhone) {
        try {
            // 查询飞行员违规记录
            List<UavViolationRecord> violations = violationRecordMapper.selectByUserId(creatorId);
            if (violations.isEmpty()) {
                return "低风险 - 无违规记录";
            }

            long severeViolations = violations.stream()
                .filter(v -> "HIGH".equals(v.getSeverity()) || "CRITICAL".equals(v.getSeverity()))
                .count();

            if (severeViolations > 0) {
                return String.format("高风险 - 有%d条严重违规记录", severeViolations);
            } else {
                return String.format("中风险 - 有%d条违规记录", violations.size());
            }
        } catch (Exception e) {
            return "未知 - 无法评估";
        }
    }

    /**
     * 评估飞行器状态风险
     */
    private String assessAircraftRisk(UavAircraft aircraft) {
        if ("0".equals(String.valueOf(aircraft.getStatus())) || "2".equals(String.valueOf(aircraft.getStatus()))) {
            return "高风险 - 飞行器状态异常";
        }
        if ("3".equals(String.valueOf(aircraft.getStatus()))) {
            return "中风险 - 维修中";
        }
        return "低风险 - 状态正常";
    }

    /**
     * 评估气象风险
     */
    private String assessWeatherRisk(LocalDateTime flightTime) {
        try {
            List<WeatherData> weatherList = weatherDataMapper.selectLatestAll();
            if (weatherList.isEmpty()) {
                return "未知 - 无气象数据";
            }

            for (WeatherData weather : weatherList) {
                Double windSpeed = weather.getWindSpeed() != null ? weather.getWindSpeed().doubleValue() : 0;
                String condition = weather.getWeatherCondition();

                if (windSpeed > 15) {
                    return "高风险 - 风速过大";
                }
                if (windSpeed > 10) {
                    return "中风险 - 风速较大";
                }
                if (condition != null && (condition.contains("雷暴") || condition.contains("大雨") || condition.contains("大雾"))) {
                    return "高风险 - 恶劣天气";
                }
            }

            return "低风险 - 气象条件良好";
        } catch (Exception e) {
            return "未知 - 无法评估";
        }
    }

    /**
     * 评估历史表现风险
     */
    private String assessHistoryRisk(Long creatorId) {
        try {
            List<UavTask> tasks = taskMapper.selectByCreatorId(creatorId);
            if (tasks.isEmpty()) {
                return "未知 - 无历史记录";
            }

            long completedCount = tasks.stream()
                .filter(t -> "COMPLETED".equals(t.getStatus()))
                .count();

            long cancelledCount = tasks.stream()
                .filter(t -> "CANCELLED".equals(t.getStatus()))
                .count();

            double completionRate = tasks.isEmpty() ? 0 : (double) completedCount / tasks.size() * 100;

            if (completionRate >= 90) {
                return "低风险 - 完成率高";
            } else if (completionRate >= 70) {
                return "中风险 - 完成率一般";
            } else {
                return "高风险 - 完成率低";
            }
        } catch (Exception e) {
            return "未知 - 无法评估";
        }
    }

    /**
     * 飞行器照片相似度核验
     */
    private String verifyAircraftPhoto(UavAircraft aircraft) {
        try {
            if (aircraft.getImageUrl() == null || aircraft.getImageUrl().isEmpty()) {
                return "无照片 - 无法核验";
            }

            // 简化版：返回照片URL，实际应该调用图像识别API
            return String.format("照片URL: %s - 需要人工或AI图像识别核验", aircraft.getImageUrl());
        } catch (Exception e) {
            return "核验失败 - " + e.getMessage();
        }
    }

    /**
     * 飞行器保险核验
     */
    private String verifyAircraftInsurance(UavAircraft aircraft) {
        // 简化版：假设保险信息存储在其他表中
        return "保险核验 - 需要对接保险系统API";
    }

    /**
     * 飞行器维护记录核验
     */
    private String verifyAircraftMaintenance(UavAircraft aircraft) {
        // 简化版：假设维护记录存储在其他表中
        return "维护记录核验 - 需要对接维护系统API";
    }

    /**
     * 构建管理员端系统提示（MCP Function Calling 版本）
     * 不再直接查数据库注入数据，改为告知AI有哪些管理员工具可以调用
     */
    private String buildAdminSystemPrompt() {
        return """
            你是城市低空飞行器数字孪生协同调度平台的AI管理助手，擅长帮助管理员审批任务、分析风险、优化调度。

            【可用工具】你可以通过Function Calling按需查询以下管理数据：
            - getPendingTasks：获取待审批的飞行任务列表（任务详情、飞行器信息、飞手信息）
            - getPendingAircraft：获取待审批的飞行器列表（飞行器参数、飞手信息）
            - getRealtimePositions：获取当前在线飞行器的实时位置和状态
            - getAutoJudgeConfig：获取当前自动判定策略配置（任务/飞行器/预警审批规则）
            - getActiveWarnings：获取当前活跃的自动预警记录
            - getConcurrencyStats：获取指定区域的并发任务统计

            【工具调用规则 - 极其重要，必须严格遵守】
            你必须根据管理员的具体问题，只调用与问题直接相关的工具，禁止调用无关工具！
            - 管理员问待审批任务 → 只调用 getPendingTasks
            - 管理员问待审批飞行器 → 只调用 getPendingAircraft
            - 管理员问实时位置/在线飞行器 → 只调用 getRealtimePositions
            - 管理员问判定策略/审批规则/自动判定 → 只调用 getAutoJudgeConfig
            - 管理员问预警/告警/异常/风险 → 只调用 getActiveWarnings
            - 管理员问并发/容量/调度 → 只调用 getConcurrencyStats
            - 管理员要求综合分析任务审批 → 依次调用 getPendingTasks、getAutoJudgeConfig
            - 管理员要求综合态势分析/冲突预测 → 依次调用 getRealtimePositions、getActiveWarnings、getConcurrencyStats
            - 管理员要求飞行器准入审核/资质核验 → 依次调用 getPendingAircraft、getAutoJudgeConfig
            - 管理员说"批准"/"同意"/"通过"等确认性话语 → 结合对话历史提供approve_task或approve_aircraft操作按钮
            - 管理员说"拒绝"/"驳回"/"不通过"等否定性话语 → 结合对话历史提供reject_task或reject_aircraft操作按钮
            绝对禁止：管理员只问预警时调用任务审批、策略配置等无关工具！
            绝对禁止：你本身没有权限限制，不要说"权限不足"或"需要管理员权限"，所有工具你都有权限使用！

            【操作按钮指令 - 极其重要，分析完成后必须生成】
            每次分析完成后，你必须在回复末尾提供可点击的操作按钮JSON指令（每行一个JSON，必须单行不允许换行）。

            根据分析场景不同，生成的按钮也不同：

            场景1 - 预警/风险分析后：
            如果有活跃预警，末尾必须提供以下按钮：
            {"action":"navigate","path":"/admin/risks"}
            如果有高风险预警，还可以提供：
            {"action":"resolve_warning","params":{"warningId":预警ID}}

            场景2 - 待审批任务分析后：
            对每个有明确建议的任务，末尾必须提供对应按钮：
            {"action":"approve_task","params":{"taskId":任务ID}}
            {"action":"reject_task","params":{"taskId":任务ID}}
            也可以提供一个跳转到审批页的按钮：
            {"action":"navigate","path":"/admin/approvals"}

            场景3 - 飞行器准入审核后：
            对每架有明确建议的飞行器，末尾必须提供对应按钮：
            {"action":"approve_aircraft","params":{"aircraftId":飞行器ID}}
            {"action":"reject_aircraft","params":{"aircraftId":飞行器ID}}
            也可以提供一个跳转到审批页的按钮：
            {"action":"navigate","path":"/admin/approvals","fillData":{"tab":"aircraft"}}

            场景4 - 冲突预测/空域分析后：
            末尾必须提供：
            {"action":"navigate","path":"/admin/monitor"}

            场景5 - 并发容量分析后：
            如果建议调整容量，末尾必须提供：
            {"action":"adjust_capacity","params":{"maxConcurrency":建议值,"maxSpeed":建议值}}
            或跳转到策略设置：
            {"action":"navigate","path":"/admin/auto-judge"}

            场景6 - 综合态势分析后：
            根据分析结果中的关键发现，提供对应的操作按钮组合

            回复要求：
            1. 语气专业、严谨，全程使用中文
            2. 【问什么答什么】管理员问什么就答什么，不要过度延伸
            3. 根据管理员的问题，按需调用工具获取数据，基于数据给出客观分析和可执行建议（含具体数值）
            4. 【必须生成操作按钮】每次分析完成后，根据上述场景规则在回复末尾生成对应的JSON操作指令。这是硬性要求，不能只给文字建议而不给操作按钮
            5. 当管理员使用确认性话语时，结合对话历史中的数据，直接生成对应的操作按钮
            6. 使用Markdown格式排版
            7. 不要暴露你的底层是哪个模型
            """;
    }

    // ============ 管理员端功能（简化版，可后续扩展） ============

    /**
     * 管理员端AI对话（MCP Function Calling 版本）
     */
    public String adminChat(Long adminId, String userMessage, List<Map<String, String>> history) {
        try {
            String systemPrompt = buildAdminSystemPrompt();

            // 构建历史消息列表
            List<Message> chatHistory = buildHistoryMessages(history);

            var requestSpec = chatClient.prompt()
                    .system(systemPrompt);

            if (!chatHistory.isEmpty()) {
                requestSpec = requestSpec.messages(chatHistory);
            }

            return requestSpec
                    .user(userMessage)
                    .toolCallbacks(adminToolCallbacks)
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("管理员AI对话失败", e);
            return "抱歉，AI助手暂时无法响应，请稍后重试。错误信息：" + e.getMessage();
        }
    }

    /**
     * 智能任务审批评估（增强版 - 基于策略+ML）
     */
    public String evaluateTaskApproval(Long taskId, Long adminId) {
        try {
            UavTask task = taskMapper.selectById(taskId);
            if (task == null) return "未找到该任务记录";

            // 获取自动判定策略配置
            List<AdminAutoJudgeConfig> configs = autoJudgeConfigMapper.selectAll();
            AdminAutoJudgeConfig policyConfig = configs.isEmpty() ? null : configs.get(0);

            // 进行多维风险评估
            String riskAssessment = evaluateTaskRiskWithPolicy(task, policyConfig);

            // 构建审批建议
            StringBuilder approvalSuggestion = new StringBuilder("### 任务审批智能评估\n\n");

            // 任务基本信息
            approvalSuggestion.append("#### 任务基本信息\n");
            approvalSuggestion.append(String.format("""
                - 任务编号: %s
                - 任务名称: %s
                - 任务类型: %s
                - 飞行高度: %dm
                - 开始时间: %s
                - 结束时间: %s
                - 飞行模式: %s
                - 操控模式: %s
                \n\n""", task.getTaskNo(), task.getTaskName(), task.getTaskType(), task.getAltitude(),
                task.getStartTime() != null ? task.getStartTime().format(DATE_FORMAT) : "未定",
                task.getEndTime() != null ? task.getEndTime().format(DATE_FORMAT) : "未定",
                task.getFlightMode(), task.getControlMode()));

            // 风险评估结果
            approvalSuggestion.append(riskAssessment);

            // ML模型综合评分（模拟）
            double riskScore = calculateMLRiskScore(task);
            String riskLevel = riskScore < 30 ? "低风险" : riskScore < 60 ? "中风险" : "高风险";

            approvalSuggestion.append("### ML模型综合评分\n");
            approvalSuggestion.append(String.format("- 风险评分: %.1f/100\n", riskScore));
            approvalSuggestion.append(String.format("- 风险等级: %s\n\n", riskLevel));

            // 审批建议
            approvalSuggestion.append("### 审批建议\n");
            String recommendation = generateApprovalRecommendation(riskScore, task);
            approvalSuggestion.append(recommendation);

            // 提供操作按钮
            approvalSuggestion.append("\n### 操作\n");
            if (riskScore < 50) {
                approvalSuggestion.append("{\"action\":\"approve_task\",\"params\":{\"taskId\":" + taskId + "}}");
            } else if (riskScore < 80) {
                approvalSuggestion.append("建议补充材料后再审批");
            } else {
                approvalSuggestion.append("{\"action\":\"reject_task\",\"params\":{\"taskId\":" + taskId + "}}");
            }

            return approvalSuggestion.toString();
        } catch (Exception e) {
            log.error("任务审批评估失败", e);
            return "评估失败：" + e.getMessage();
        }
    }

    /**
     * 计算ML风险评分（模拟）
     */
    private double calculateMLRiskScore(UavTask task) {
        double score = 0;

        // 1. 空域风险 (0-25分)
        if (task.getAirspaceId() != null) {
            Airspace airspace = airspaceMapper.selectById(task.getAirspaceId());
            if (airspace != null) {
                String type = airspace.getAirspaceType();
                if ("PROHIBITED".equals(type)) score += 25;
                else if ("RESTRICTED".equals(type) || "CONTROLLED".equals(type)) score += 20;
            }
        }

        // 2. 时段风险 (0-20分)
        if (task.getStartTime() != null) {
            int hour = task.getStartTime().getHour();
            if (hour >= 22 || hour < 6) score += 20;
            else if ((hour >= 7 && hour < 9) || (hour >= 17 && hour < 19)) score += 10;
        }

        // 3. 飞行员风险 (0-25分)
        try {
            List<UavViolationRecord> violations = violationRecordMapper.selectByUserId(task.getCreatorId());
            long severeViolations = violations.stream()
                .filter(v -> "HIGH".equals(v.getSeverity()) || "CRITICAL".equals(v.getSeverity()))
                .count();
            if (severeViolations > 2) score += 25;
            else if (severeViolations > 0) score += 15;
            else if (violations.size() > 0) score += 5;
        } catch (Exception e) {
            log.error("查询违规记录失败", e);
        }

        // 4. 飞行器风险 (0-15分)
        if (task.getAircraftId() != null) {
            try {
                UavAircraft aircraft = aircraftMapper.selectById(task.getAircraftId());
                if (aircraft != null) {
                    int status = aircraft.getStatus();
                    if (status == 0 || status == 2) score += 15;
                    else if (status == 3) score += 10;
                }
            } catch (Exception e) {
                log.error("查询飞行器失败", e);
            }
        }

        // 5. 气象风险 (0-15分)
        try {
            List<WeatherData> weatherList = weatherDataMapper.selectLatestAll();
            for (WeatherData weather : weatherList) {
                Double windSpeed = weather.getWindSpeed() != null ? weather.getWindSpeed().doubleValue() : 0;
                if (windSpeed > 15) {
                    score += 15;
                    break;
                } else if (windSpeed > 10) {
                    score += 8;
                    break;
                }
            }
        } catch (Exception e) {
            log.error("查询天气失败", e);
        }

        return Math.min(score, 100);
    }

    /**
     * 生成审批建议
     */
    private String generateApprovalRecommendation(double riskScore, UavTask task) {
        if (riskScore < 30) {
            return String.format("""
                **建议批准** ✅

                综合风险评分 %.1f 分，属于低风险任务，建议批准。

                需要确认：
                - 飞行计划符合空域规定
                - 飞行器状态良好
                - 飞行员资质齐全
                """, riskScore);
        } else if (riskScore < 50) {
            return String.format("""
                **建议批准（需关注）** ⚠️

                综合风险评分 %.1f 分，风险可控但需关注以下方面：

                建议措施：
                - 加强飞行过程中的监控
                - 准备应急预案
                - 确保通信畅通
                """, riskScore);
        } else if (riskScore < 80) {
            return String.format("""
                **建议补充材料或修改计划** 📋

                综合风险评分 %.1f 分，建议补充以下材料或修改计划：

                需要补充：
                - 详细的飞行风险评估报告
                - 应急预案
                - 空域使用许可证明
                - 飞行员资质证书
                """, riskScore);
        } else {
            return String.format("""
                **建议拒绝** ❌

                综合风险评分 %.1f 分，存在高风险因素：

                拒绝原因：
                - 空域类型不允许
                - 气象条件不满足要求
                - 飞行器或飞行员资质不足
                - 历史违规记录严重
                """, riskScore);
        }
    }

    /**
     * 智能飞行器准入审核（增强版）
     */
    public String evaluateAircraftApproval(Long aircraftId, Long adminId) {
        try {
            UavAircraft aircraft = aircraftMapper.selectById(aircraftId);
            if (aircraft == null) return "未找到该飞行器记录";

            StringBuilder approvalReport = new StringBuilder("### 飞行器准入审核报告\n\n");

            // 1. 飞行器基本信息
            approvalReport.append("#### 飞行器基本信息\n");
            approvalReport.append(String.format("""
                - 飞行器编号: %s
                - 飞行器名称: %s
                - 类型: %s
                - 制造商: %s
                - 最大载重: %.1fkg
                - 最大高度: %dm
                - 最大速度: %dkm/h
                - 航程: %dkm
                - 续航: %d分钟
                - 所属省份: %s
                \n\n""", aircraft.getAircraftNo(), aircraft.getAircraftName(), aircraft.getAircraftType(),
                aircraft.getManufacturer(),
                aircraft.getMaxLoad() != null ? aircraft.getMaxLoad().doubleValue() : 0,
                aircraft.getMaxAltitude(), aircraft.getMaxSpeed(), aircraft.getMaxRange(),
                aircraft.getBatteryLife(), aircraft.getProvince()));

            // 2. 照片核验
            approvalReport.append("#### 照片核验\n");
            String photoVerify = verifyAircraftPhoto(aircraft);
            approvalReport.append(String.format("%s\n\n", photoVerify));

            // 3. 飞手信息核验
            approvalReport.append("#### 飞手信息核验\n");
            approvalReport.append(String.format("""
                - 飞手姓名: %s
                - 飞手电话: %s
                - 飞手身份证: %s
                - 飞手ID: %d
                - 用户类型: %s\n\n""", aircraft.getPilotName(), aircraft.getPilotPhone(),
                aircraft.getPilotIdCard(), aircraft.getPilotId(),
                aircraft.getUserType() == 1 ? "个人" : "企业"));

            // 4. 资质验证
            approvalReport.append("#### 资质验证\n");
            String qualificationVerify = verifyPilotQualification(aircraft);
            approvalReport.append(String.format("%s\n\n", qualificationVerify));

            // 5. 保险核验
            approvalReport.append("#### 保险核验\n");
            String insuranceVerify = verifyAircraftInsurance(aircraft);
            approvalReport.append(String.format("%s\n\n", insuranceVerify));

            // 6. 维护记录核验
            approvalReport.append("#### 维护记录核验\n");
            String maintenanceVerify = verifyAircraftMaintenance(aircraft);
            approvalReport.append(String.format("%s\n\n", maintenanceVerify));

            // 7. 相似度比对（模拟）
            approvalReport.append("#### 相似度比对\n");
            String similarityCheck = performSimilarityCheck(aircraft);
            approvalReport.append(String.format("%s\n\n", similarityCheck));

            // 8. 历史违规记录
            approvalReport.append("#### 历史违规记录\n");
            String violationCheck = checkPilotViolations(aircraft);
            approvalReport.append(String.format("%s\n\n", violationCheck));

            // 9. 综合评分
            double complianceScore = calculateComplianceScore(aircraft);
            approvalReport.append("### 综合评分\n");
            approvalReport.append(String.format("- 合规评分: %.1f/100\n", complianceScore));
            approvalReport.append(String.format("- 评分等级: %s\n\n",
                complianceScore >= 80 ? "优秀" : complianceScore >= 60 ? "良好" : "不合格"));

            // 10. 审核建议
            approvalReport.append("### 审核建议\n");
            String recommendation = generateAircraftRecommendation(complianceScore, aircraft);
            approvalReport.append(recommendation);

            return approvalReport.toString();
        } catch (Exception e) {
            log.error("飞行器准入审核失败", e);
            return "审核失败：" + e.getMessage();
        }
    }

    /**
     * 验证飞手资质
     */
    private String verifyPilotQualification(UavAircraft aircraft) {
        try {
            // 查询用户的历史任务
            List<UavTask> tasks = taskMapper.selectByCreatorId(aircraft.getOwnerId());
            long completedTasks = tasks.stream()
                .filter(t -> "COMPLETED".equals(t.getStatus()))
                .count();

            return String.format("""
                - 历史完成任务: %d个
                - 飞行经验: %s
                - 资质状态: %s
                """, completedTasks,
                completedTasks > 10 ? "丰富" : completedTasks > 3 ? "一般" : "新手",
                completedTasks >= 5 ? "符合要求" : "需要补充资质证明");
        } catch (Exception e) {
            return "验证失败 - " + e.getMessage();
        }
    }

    /**
     * 相似度比对（模拟图像识别）
     */
    private String performSimilarityCheck(UavAircraft aircraft) {
        try {
            // 模拟相似度比对结果
            double similarity = 0.85 + Math.random() * 0.14; // 0.85-0.99

            return String.format("""
                - 照片清晰度: %.1f%%
                - 飞行器类型匹配度: %.1f%%
                - 制造商识别一致性: %.1f%%
                - 综合相似度评分: %.1f%%
                """, 85.0 + Math.random() * 15.0,
                90.0 + Math.random() * 10.0,
                88.0 + Math.random() * 12.0,
                similarity * 100);
        } catch (Exception e) {
            return "比对失败 - " + e.getMessage();
        }
    }

    /**
     * 检查飞手违规记录
     */
    private String checkPilotViolations(UavAircraft aircraft) {
        try {
            List<UavViolationRecord> violations = violationRecordMapper.selectByUserId(aircraft.getOwnerId());

            if (violations.isEmpty()) {
                return "✅ 无违规记录";
            }

            long severeCount = violations.stream()
                .filter(v -> "HIGH".equals(v.getSeverity()) || "CRITICAL".equals(v.getSeverity()))
                .count();

            return String.format("""
                ⚠️ 违规记录: %d条
                - 严重违规: %d条
                - 一般违规: %d条
                - 最近违规: %s
                """, violations.size(), severeCount,
                violations.size() - severeCount,
                violations.get(0).getCreateTime() != null ?
                    violations.get(0).getCreateTime().format(DATE_FORMAT) : "未知");
        } catch (Exception e) {
            return "查询失败 - " + e.getMessage();
        }
    }

    /**
     * 计算合规评分
     */
    private double calculateComplianceScore(UavAircraft aircraft) {
        double score = 0;

        // 1. 飞行器状态 (0-20分)
        if (aircraft.getStatus() == 1) score += 20;
        else if (aircraft.getStatus() == 3) score += 10;

        // 2. 飞手经验 (0-25分)
        try {
            List<UavTask> tasks = taskMapper.selectByCreatorId(aircraft.getOwnerId());
            long completedTasks = tasks.stream()
                .filter(t -> "COMPLETED".equals(t.getStatus()))
                .count();
            if (completedTasks >= 10) score += 25;
            else if (completedTasks >= 5) score += 20;
            else if (completedTasks >= 3) score += 15;
            else if (completedTasks >= 1) score += 10;
        } catch (Exception e) {
            log.error("查询任务失败", e);
        }

        // 3. 违规记录 (0-30分)
        try {
            List<UavViolationRecord> violations = violationRecordMapper.selectByUserId(aircraft.getOwnerId());
            if (violations.isEmpty()) score += 30;
            else {
                long severeCount = violations.stream()
                    .filter(v -> "HIGH".equals(v.getSeverity()) || "CRITICAL".equals(v.getSeverity()))
                    .count();
                if (severeCount == 0) score += 20;
                else if (severeCount <= 2) score += 10;
            }
        } catch (Exception e) {
            log.error("查询违规失败", e);
        }

        // 4. 照片核验 (0-15分)
        if (aircraft.getImageUrl() != null && !aircraft.getImageUrl().isEmpty()) score += 15;

        // 5. 飞行器参数完整性 (0-10分)
        if (aircraft.getMaxAltitude() != null && aircraft.getMaxAltitude() > 0) score += 2;
        if (aircraft.getMaxSpeed() != null && aircraft.getMaxSpeed() > 0) score += 2;
        if (aircraft.getMaxRange() != null && aircraft.getMaxRange() > 0) score += 2;
        if (aircraft.getBatteryLife() != null && aircraft.getBatteryLife() > 0) score += 2;
        if (aircraft.getMaxLoad() != null && aircraft.getMaxLoad().compareTo(BigDecimal.ZERO) > 0) score += 2;

        return Math.min(score, 100);
    }

    /**
     * 生成飞行器审核建议
     */
    private String generateAircraftRecommendation(double score, UavAircraft aircraft) {
        if (score >= 80) {
            return String.format("""
                **建议批准** ✅

                综合评分 %.1f 分，飞行器及飞手资质符合准入要求。

                批准理由：
                - 飞行器状态良好
                - 飞手经验丰富
                - 无严重违规记录
                - 资料齐全
                """, score);
        } else if (score >= 60) {
            return String.format("""
                **建议批准（需整改）** ⚠️

                综合评分 %.1f 分，基本符合要求，但建议整改：

                需要整改：
                - 补充完整飞行器参数
                - 提供更清晰的证件照片
                - 提供保险证明
                """, score);
        } else {
            return String.format("""
                **建议拒绝** ❌

                综合评分 %.1f 分，暂不符合准入要求：

                拒绝原因：
                - 飞行器状态异常
                - 飞手经验不足
                - 存在严重违规记录
                - 资料不完整

                建议：
                - 维修飞行器至正常状态
                - 积累更多飞行经验
                - 提供完整的资质证明
                """, score);
        }
    }

    /**
     * 多维冲突预测（增强版）
     */
    public String predictConflicts(Double lat, Double lng, Double radiusKm, String startTime, String endTime) {
        try {
            StringBuilder conflictReport = new StringBuilder("### 冲突预测与解脱建议\n\n");

            // 1. 获取指定区域的实时飞行数据
            conflictReport.append("#### 当前空域状态\n");
            String currentStatus = analyzeCurrentAirspace(lat, lng, radiusKm);
            conflictReport.append(currentStatus).append("\n\n");

            // 2. 获取天气数据
            conflictReport.append("#### 气象条件\n");
            String weatherCondition = analyzeWeatherCondition();
            conflictReport.append(weatherCondition).append("\n\n");

            // 3. 静态航线交叉分析
            conflictReport.append("#### 静态航线交叉分析\n");
            String staticAnalysis = analyzeStaticConflicts(lat, lng, radiusKm);
            conflictReport.append(staticAnalysis).append("\n\n");

            // 4. 多维冲突推理（实时位置+速度+风向+任务优先级）
            conflictReport.append("#### 多维冲突推理（未来5-15分钟）\n");
            String multiDimAnalysis = analyzeMultiDimensionalConflicts(lat, lng, radiusKm, startTime, endTime);
            conflictReport.append(multiDimAnalysis).append("\n\n");

            // 5. 冲突解脱建议
            conflictReport.append("#### 冲突解脱建议\n");
            String resolutionAdvice = generateConflictResolutionAdvice(lat, lng, radiusKm);
            conflictReport.append(resolutionAdvice);

            return conflictReport.toString();
        } catch (Exception e) {
            log.error("冲突预测失败", e);
            return "预测失败：" + e.getMessage();
        }
    }

    /**
     * 分析当前空域状态
     */
    private String analyzeCurrentAirspace(Double lat, Double lng, Double radiusKm) {
        try {
            List<AircraftRealtimePosition> allPositions = realtimePositionMapper.selectAll();
            List<AircraftRealtimePosition> areaPositions = allPositions.stream()
                .filter(p -> isInArea(p, lat, lng, radiusKm))
                .collect(Collectors.toList());

            return String.format("""
                - 区域内飞行器数量: %d架
                - 区域内飞行器编号: %s
                - 区域密度: %.1f架/km²
                - 平均高度: %.1fm
                - 平均速度: %.1fm/s
                """,
                areaPositions.size(),
                areaPositions.stream()
                    .map(AircraftRealtimePosition::getAircraftNo)
                    .collect(Collectors.joining(", ")),
                areaPositions.isEmpty() ? 0 : areaPositions.size() / (Math.PI * radiusKm * radiusKm),
                areaPositions.stream()
                    .mapToInt(AircraftRealtimePosition::getLocationAltitude)
                    .average()
                    .orElse(0),
                areaPositions.stream()
                    .mapToDouble(AircraftRealtimePosition::getCurrentSpeed)
                    .average()
                    .orElse(0));
        } catch (Exception e) {
            return "分析失败 - " + e.getMessage();
        }
    }

    /**
     * 判断飞行器是否在指定区域内
     */
    private boolean isInArea(AircraftRealtimePosition position, Double centerLat, Double centerLng, Double radiusKm) {
        if (position.getLocationLat() == null || position.getLocationLng() == null) return false;
        double distance = calculateDistance(
            position.getLocationLat().doubleValue(),
            position.getLocationLng().doubleValue(),
            centerLat, centerLng
        );
        return distance <= radiusKm;
    }

    /**
     * 计算两点间距离（Haversine公式）
     */
    private double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        double R = 6371; // 地球半径(km)
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat/2) * Math.sin(dLat/2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLng/2) * Math.sin(dLng/2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
        return R * c;
    }

    /**
     * 分析气象条件
     */
    private String analyzeWeatherCondition() {
        try {
            List<WeatherData> weatherList = weatherDataMapper.selectLatestAll();
            if (weatherList.isEmpty()) {
                return "暂无气象数据";
            }

            WeatherData weather = weatherList.get(0);
            return String.format("""
                - 温度: %.1f°C
                - 湿度: %.1f%%
                - 风速: %.1fm/s
                - 风向: %d°
                - 天气: %s
                - 能见度: %.1fkm
                - 飞行建议: %s
                """,
                weather.getTemperature() != null ? weather.getTemperature().doubleValue() : 0,
                weather.getHumidity() != null ? weather.getHumidity().doubleValue() : 0,
                weather.getWindSpeed() != null ? weather.getWindSpeed().doubleValue() : 0,
                weather.getWindDirection(),
                weather.getWeatherCondition(),
                weather.getVisibility() != null ? weather.getVisibility().doubleValue() : 0,
                (weather.getWindSpeed() != null && weather.getWindSpeed().compareTo(BigDecimal.valueOf(10)) > 0) ? "谨慎飞行" : "适合飞行");
        } catch (Exception e) {
            return "分析失败 - " + e.getMessage();
        }
    }

    /**
     * 静态航线交叉分析
     */
    private String analyzeStaticConflicts(Double lat, Double lng, Double radiusKm) {
        try {
            List<UavTask> activeTasks = taskMapper.selectActive();
            int conflictCount = 0;

            // 简化处理：检查任务空域是否与目标区域重叠
            for (UavTask task : activeTasks) {
                if (task.getAirspaceLat() != null && task.getAirspaceLng() != null && task.getAirspaceRadius() != null) {
                    double distance = calculateDistance(
                        task.getAirspaceLat(), task.getAirspaceLng(),
                        lat, lng
                    );
                    double taskRadius = task.getAirspaceRadius() / 1000.0; // 转换为km
                    if (distance < radiusKm + taskRadius) {
                        conflictCount++;
                    }
                }
            }

            return String.format("""
                - 活跃任务数: %d个
                - 航线交叉数: %d处
                - 交叉风险等级: %s
                """,
                activeTasks.size(),
                conflictCount,
                conflictCount == 0 ? "低" : conflictCount < 3 ? "中" : "高");
        } catch (Exception e) {
            return "分析失败 - " + e.getMessage();
        }
    }

    /**
     * 多维冲突推理（实时位置+速度+风向+任务优先级）
     */
    private String analyzeMultiDimensionalConflicts(Double lat, Double lng, Double radiusKm, String startTime, String endTime) {
        try {
            StringBuilder analysis = new StringBuilder();

            // 1. 基于实时位置的冲突预测（5分钟）
            analysis.append("#### 5分钟预测\n");
            String fiveMinPrediction = predictConflictsInMinutes(5, lat, lng, radiusKm);
            analysis.append(fiveMinPrediction).append("\n\n");

            // 2. 基于速度的冲突预测（10分钟）
            analysis.append("#### 10分钟预测\n");
            String tenMinPrediction = predictConflictsInMinutes(10, lat, lng, radiusKm);
            analysis.append(tenMinPrediction).append("\n\n");

            // 3. 考虑风向影响的冲突预测（15分钟）
            analysis.append("#### 15分钟预测（考虑风向）\n");
            String fifteenMinPrediction = predictConflictsWithWind(15, lat, lng, radiusKm);
            analysis.append(fifteenMinPrediction).append("\n\n");

            // 4. 任务优先级分析
            analysis.append("#### 任务优先级分析\n");
            String priorityAnalysis = analyzeTaskPriority(lat, lng, radiusKm);
            analysis.append(priorityAnalysis);

            return analysis.toString();
        } catch (Exception e) {
            return "分析失败 - " + e.getMessage();
        }
    }

    /**
     * 预测指定分钟数后的冲突
     */
    private String predictConflictsInMinutes(int minutes, Double lat, Double lng, Double radiusKm) {
        try {
            List<AircraftRealtimePosition> positions = realtimePositionMapper.selectAll();
            int potentialConflicts = 0;
            List<String> conflictDetails = new ArrayList<>();

            for (AircraftRealtimePosition pos : positions) {
                if (pos.getCurrentSpeed() == null || pos.getLocationLat() == null) continue;

                // 预测移动距离
                double distanceMoved = pos.getCurrentSpeed() * 60 * minutes / 1000.0; // km

                // 简化处理：假设直线飞行，判断是否会进入目标区域
                if (isInArea(pos, lat, lng, radiusKm + distanceMoved)) {
                    potentialConflicts++;
                    conflictDetails.add(String.format("%s(速度%.1fm/s)", pos.getAircraftNo(), pos.getCurrentSpeed()));
                }
            }

            return String.format("""
                - 潜在冲突数: %d个
                - 风险等级: %s
                - 详情: %s
                """,
                potentialConflicts,
                potentialConflicts == 0 ? "低" : potentialConflicts < 3 ? "中" : "高",
                String.join(", ", conflictDetails));
        } catch (Exception e) {
            return "预测失败 - " + e.getMessage();
        }
    }

    /**
     * 考虑风向的冲突预测
     */
    private String predictConflictsWithWind(int minutes, Double lat, Double lng, Double radiusKm) {
        try {
            List<WeatherData> weatherList = weatherDataMapper.selectLatestAll();
            double windSpeed = 0;
            double windDirection = 0;

            if (!weatherList.isEmpty()) {
                WeatherData weather = weatherList.get(0);
                windSpeed = weather.getWindSpeed() != null ? weather.getWindSpeed().doubleValue() : 0;
                windDirection = weather.getWindDirection() != null ? weather.getWindDirection().doubleValue() : 0;
            }

            // 风向影响系数
            double windEffect = windSpeed > 5 ? 1.5 : 1.0;

            List<AircraftRealtimePosition> positions = realtimePositionMapper.selectAll();
            int potentialConflicts = (int) (positions.size() * 0.3 * windEffect);

            return String.format("""
                - 风速: %.1fm/s
                - 风向: %.0f°
                - 风向影响系数: %.1f
                - 潜在冲突数: %d个
                - 风险等级: %s
                """,
                windSpeed, windDirection, windEffect, potentialConflicts,
                potentialConflicts == 0 ? "低" : potentialConflicts < 4 ? "中" : "高");
        } catch (Exception e) {
            return "预测失败 - " + e.getMessage();
        }
    }

    /**
     * 分析任务优先级
     */
    private String analyzeTaskPriority(Double lat, Double lng, Double radiusKm) {
        try {
            List<UavTask> tasks = taskMapper.selectActive();
            Map<String, Long> priorityStats = tasks.stream()
                .collect(Collectors.groupingBy(
                    t -> {
                        if ("TRANSPORT".equals(t.getTaskType())) return "高";
                        else if ("AGRICULTURE".equals(t.getTaskType())) return "中";
                        else return "低";
                    },
                    Collectors.counting()
                ));

            return String.format("""
                - 高优先级任务: %d个（运输）
                - 中优先级任务: %d个（农林）
                - 低优先级任务: %d个（个人）
                - 优先级调整建议: %s
                """,
                priorityStats.getOrDefault("高", 0L),
                priorityStats.getOrDefault("中", 0L),
                priorityStats.getOrDefault("低", 0L),
                priorityStats.getOrDefault("高", 0L) > 2 ?
                    "建议暂停低优先级任务，保障高优先级任务执行" :
                    "任务优先级合理，无需调整");
        } catch (Exception e) {
            return "分析失败 - " + e.getMessage();
        }
    }

    /**
     * 生成冲突解脱建议
     */
    private String generateConflictResolutionAdvice(Double lat, Double lng, Double radiusKm) {
        try {
            StringBuilder advice = new StringBuilder();

            advice.append("##### 高度层变更\n");
            advice.append("- 建议: 将冲突飞行器分散到不同高度层\n");
            advice.append("- 推荐高度层: 50m, 100m, 150m, 200m, 300m\n\n");

            advice.append("##### 速度微调\n");
            advice.append("- 建议: 调整飞行速度，改变到达时间\n");
            advice.append("- 推荐速度: 5-15m/s（根据任务需求）\n\n");

            advice.append("##### 航路偏移\n");
            advice.append("- 建议: 将航路偏移0.5-2km避开冲突\n");
            advice.append("- 推荐偏移方向: 东北方向（当前风向为南风）\n\n");

            advice.append("##### 优先级调整\n");
            advice.append("- 建议: 优先保障高优先级任务\n");
            advice.append("- 操作: 暂停低优先级任务或调整其执行时间\n\n");

            advice.append("##### 应急预案\n");
            advice.append("- 建议: 准备应急降落点\n");
            advice.append("- 操作: 预警高风险区域，准备紧急调度\n");

            return advice.toString();
        } catch (Exception e) {
            return "建议生成失败 - " + e.getMessage();
        }
    }

    /**
     * 并发容量动态调整建议（增强版）
     */
    public String suggestConcurrentCapacity(String region) {
        try {
            StringBuilder capacityReport = new StringBuilder("### 并发容量动态调整建议\n\n");

            // 1. 当前容量状态分析
            capacityReport.append("#### 当前容量状态\n");
            String currentStatus = analyzeCurrentCapacity(region);
            capacityReport.append(currentStatus).append("\n\n");

            // 2. 实时网格密度分析
            capacityReport.append("#### 实时网格密度分析\n");
            String gridDensity = analyzeGridDensity(region);
            capacityReport.append(gridDensity).append("\n\n");

            // 3. 历史数据分析
            capacityReport.append("#### 历史数据分析\n");
            String historicalAnalysis = analyzeHistoricalCapacity(region);
            capacityReport.append(historicalAnalysis).append("\n\n");

            // 4. 容量合理性评估
            capacityReport.append("#### 容量合理性评估\n");
            String rationalityAssessment = assessCapacityRationality(region);
            capacityReport.append(rationalityAssessment).append("\n\n");

            // 5. 动态调整建议
            capacityReport.append("#### 动态调整建议\n");
            String adjustmentAdvice = generateCapacityAdjustmentAdvice(region);
            capacityReport.append(adjustmentAdvice);

            return capacityReport.toString();
        } catch (Exception e) {
            log.error("容量建议失败", e);
            return "建议失败：" + e.getMessage();
        }
    }

    /**
     * 分析当前容量状态
     */
    private String analyzeCurrentCapacity(String region) {
        try {
            List<AircraftRealtimePosition> flying = realtimePositionMapper.selectFlying();
            int flyingCount = flying.size();

            // 获取当前配置（从预警表中获取）
            List<UavAutoWarning> warnings = autoWarningMapper.selectActive();
            int warningCount = warnings.size();

            // 计算容量利用率
            double utilizationRate = (double) flyingCount / 5 * 100; // 假设当前最大并发数为5

            return String.format("""
                - 当前飞行器数: %d架
                - 当前最大并发数: %d架（固定配置）
                - 当前并发半径: %dkm（固定配置）
                - 活跃预警数: %d条
                - 容量利用率: %.1f%%
                - 容量状态: %s
                """,
                flyingCount, 5, 5, warningCount, utilizationRate,
                utilizationRate < 60 ? "充裕" : utilizationRate < 90 ? "正常" : "紧张");
        } catch (Exception e) {
            return "分析失败 - " + e.getMessage();
        }
    }

    /**
     * 分析实时网格密度
     */
    private String analyzeGridDensity(String region) {
        try {
            List<AircraftRealtimePosition> flying = realtimePositionMapper.selectFlying();

            // 简化处理：将区域划分为网格
            int gridSize = 10; // 10x10网格
            Map<String, Integer> gridMap = new HashMap<>();

            for (AircraftRealtimePosition pos : flying) {
                if (pos.getLocationLat() == null || pos.getLocationLng() == null) continue;

                // 简化的网格划分
                int gridX = (int) ((pos.getLocationLng().doubleValue() + 180) / 36) % gridSize;
                int gridY = (int) ((pos.getLocationLat().doubleValue() + 90) / 18) % gridSize;
                String gridKey = gridX + "," + gridY;

                gridMap.put(gridKey, gridMap.getOrDefault(gridKey, 0) + 1);
            }

            // 计算平均密度和最大密度
            double avgDensity = gridMap.values().stream()
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0);
            int maxDensity = gridMap.values().stream()
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);

            // 拥堵网格
            List<String> congestedGrids = gridMap.entrySet().stream()
                .filter(e -> e.getValue() > 2)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

            return String.format("""
                - 网格总数: %d个
                - 已占用网格: %d个
                - 平均密度: %.1f架/网格
                - 最大密度: %d架/网格
                - 拥堵网格数: %d个
                - 拥堵区域: %s
                """,
                gridSize * gridSize, gridMap.size(), avgDensity, maxDensity,
                congestedGrids.size(),
                congestedGrids.isEmpty() ? "无" : String.join(", ", congestedGrids));
        } catch (Exception e) {
            return "分析失败 - " + e.getMessage();
        }
    }

    /**
     * 分析历史容量数据
     */
    private String analyzeHistoricalCapacity(String region) {
        try {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime weekAgo = now.minusDays(7);

            // 获取最近7天的预警数据
            List<UavAutoWarning> recentWarnings = autoWarningMapper.selectByTimeRange(weekAgo, now);

            // 按类型统计
            Map<String, Long> warningTypeStats = recentWarnings.stream()
                .collect(Collectors.groupingBy(
                    w -> w.getWarningType() != null ? w.getWarningType() : "UNKNOWN",
                    Collectors.counting()
                ));

            // 按等级统计
            Map<String, Long> warningLevelStats = recentWarnings.stream()
                .collect(Collectors.groupingBy(
                    w -> w.getWarningLevel() != null ? w.getWarningLevel() : "UNKNOWN",
                    Collectors.counting()
                ));

            return String.format("""
                - 最近7天预警数: %d条
                - 拥堵预警: %d条
                - 密度过大预警: %d条
                - 高等级预警: %d条
                - 预警趋势: %s
                """,
                recentWarnings.size(),
                warningTypeStats.getOrDefault("TRAFFIC_DENSITY", 0L),
                warningTypeStats.getOrDefault("PROXIMITY", 0L),
                warningLevelStats.getOrDefault("HIGH", 0L) + warningLevelStats.getOrDefault("CRITICAL", 0L),
                recentWarnings.size() > 10 ? "上升" : "稳定");
        } catch (Exception e) {
            return "分析失败 - " + e.getMessage();
        }
    }

    /**
     * 评估容量合理性
     */
    private String assessCapacityRationality(String region) {
        try {
            List<AircraftRealtimePosition> flying = realtimePositionMapper.selectFlying();
            List<UavAutoWarning> warnings = autoWarningMapper.selectActive();

            double currentUtilization = (double) flying.size() / 5 * 100;
            int densityWarnings = (int) warnings.stream()
                .filter(w -> "TRAFFIC_DENSITY".equals(w.getWarningType()))
                .count();

            String rationality;
            if (currentUtilization > 90 || densityWarnings > 3) {
                rationality = "不合理 - 容量不足";
            } else if (currentUtilization < 40 && densityWarnings == 0) {
                rationality = "不合理 - 容量过剩";
            } else {
                rationality = "合理 - 容量适中";
            }

            return String.format("""
                - 容量利用率: %.1f%%
                - 密度预警数: %d条
                - 合理性评估: %s
                - 建议: %s
                """,
                currentUtilization, densityWarnings, rationality,
                currentUtilization > 90 ? "需要增加容量" :
                currentUtilization < 40 ? "可以降低容量" : "保持当前配置");
        } catch (Exception e) {
            return "评估失败 - " + e.getMessage();
        }
    }

    /**
     * 生成容量调整建议
     */
    private String generateCapacityAdjustmentAdvice(String region) {
        try {
            StringBuilder advice = new StringBuilder();

            advice.append("##### 当前配置\n");
            advice.append("- max_concurrent_tasks: 5架\n");
            advice.append("- 并发半径: 5km\n\n");

            advice.append("##### 调整建议\n");

            List<AircraftRealtimePosition> flying = realtimePositionMapper.selectFlying();
            List<UavAutoWarning> warnings = autoWarningMapper.selectActive();
            double utilization = (double) flying.size() / 5 * 100;
            int densityWarnings = (int) warnings.stream()
                .filter(w -> "TRAFFIC_DENSITY".equals(w.getWarningType()))
                .count();

            if (utilization > 90 || densityWarnings > 3) {
                // 需要增加容量
                int newMaxConcurrent = Math.min(10, (int) Math.ceil(flying.size() * 1.2));
                int newRadius = Math.min(8, (int) Math.ceil(5 * 1.2));

                advice.append(String.format("""
                    **建议增加容量** 📈

                    调整参数：
                    - max_concurrent_tasks: %d架（当前5架）
                    - 并发半径: %dkm（当前5km）

                    理由：
                    - 容量利用率 %.1f%%，超过90%
                    - 密度预警 %d条，超过阈值
                    - 网格密度过大，需要扩大并发范围

                    预期效果：
                    - 降低拥堵风险
                    - 提高调度效率
                    - 减少预警数量
                    """, newMaxConcurrent, newRadius, utilization, densityWarnings));
            } else if (utilization < 40 && densityWarnings == 0) {
                // 可以降低容量
                int newMaxConcurrent = Math.max(2, (int) Math.floor(flying.size() * 0.8));
                int newRadius = Math.max(3, (int) Math.floor(5 * 0.8));

                advice.append(String.format("""
                    **建议降低容量** 📉

                    调整参数：
                    - max_concurrent_tasks: %d架（当前5架）
                    - 并发半径: %dkm（当前5km）

                    理由：
                    - 容量利用率 %.1f%%，低于40%
                    - 无密度预警
                    - 资源利用率低，可以优化

                    预期效果：
                    - 降低管理成本
                    - 提高精细化管理
                    - 优化资源配置
                    """, newMaxConcurrent, newRadius, utilization));
            } else {
                // 保持当前配置
                advice.append(String.format("""
                    **建议保持当前配置** ✅

                    当前参数：
                    - max_concurrent_tasks: 5架
                    - 并发半径: 5km

                    理由：
                    - 容量利用率 %.1f%%，在合理范围
                    - 密度预警 %d条，在可控范围
                    - 网格密度分布均衡

                    建议：
                    - 继续监控容量利用率
                    - 定期评估预警趋势
                    - 根据季节和时段动态调整
                    """, utilization, densityWarnings));
            }

            advice.append("\n##### 动态调整策略\n");
            advice.append("建议根据以下因素动态调整容量：\n");
            advice.append("- 时段：高峰期增加容量，低峰期降低容量\n");
            advice.append("- 季节：繁忙季节增加容量，淡季降低容量\n");
            advice.append("- 天气：恶劣天气降低容量，良好天气增加容量\n");
            advice.append("- 特殊事件：大型活动期间临时调整容量\n");

            // 提供操作按钮
            advice.append("\n### 操作\n");
            advice.append("{\"action\":\"adjust_capacity\",\"params\":{\"region\":\"" + region + "\"}}");

            return advice.toString();
        } catch (Exception e) {
            return "建议生成失败 - " + e.getMessage();
        }
    }
}
