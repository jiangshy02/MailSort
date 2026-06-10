package com.mailsort.service;

import com.mailsort.entity.Email;
import com.mailsort.repository.EmailRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class ClassificationService {

    private final EmailRepository emailRepository;

    private static final Map<Pattern, String> RULES = Map.ofEntries(
            Map.entry(Pattern.compile("(?i)(bank|银行|statement|账单|invoice|receipt|payment|扣款|消费)"), "账单/财务"),
            Map.entry(Pattern.compile("(?i)(security|安全|verify|验证|authenticate|登录|login|password|密码|alert|警告)"), "重要/安全"),
            Map.entry(Pattern.compile("(?i)(meeting|会议|calendar|日程|schedule|invitation|邀请|zoom|teams)"), "工作/会议"),
            Map.entry(Pattern.compile("(?i)(newsletter|subscribe|订阅|weekly|digest|周报|月刊)"), "订阅/周报"),
            Map.entry(Pattern.compile("(?i)(promo|deal|offer|discount|sale|促销|优惠|打折|抢购|秒杀)"), "促销/营销"),
            Map.entry(Pattern.compile("(?i)(github|gitlab|jira|confluence|jenkins|code review|PR|pull request|commit|build)"), "工作/开发"),
            Map.entry(Pattern.compile("(?i)(no-?reply|noreply|donotreply|notification|notify)"), "通知/系统"),
            Map.entry(Pattern.compile("(?i)(social|twitter|facebook|linkedin|weibo|微博|知乎|zhihu|掘金|segmentfault)"), "社交/社区"),
            Map.entry(Pattern.compile("(?i)(order|订单|ship|发货|track|物流|taobao|jd\\.com|tmall|天猫)"), "促销/营销")
    );

    public void classify(Email email) {
        String text = (email.getSubject() + " " + (email.getBodyText() != null ? email.getBodyText() : "")).toLowerCase();

        for (Map.Entry<Pattern, String> rule : RULES.entrySet()) {
            if (rule.getKey().matcher(text).find()) {
                email.setCategory(rule.getValue());
                email.setCategorySource("RULE");
                emailRepository.save(email);
                return;
            }
        }

        // Default: try to detect reply-needed
        if (Pattern.compile("(?i)(请回复|please reply|RSVP|let me know|tell me|urgent|紧急)").matcher(text).find()) {
            email.setCategory("待回复");
            email.setCategorySource("RULE");
            emailRepository.save(email);
            return;
        }

        // P3: send to LLM for classification
        // For now, default to 未分类
        email.setCategory("未分类");
        email.setCategorySource("RULE");
        emailRepository.save(email);
    }
}
