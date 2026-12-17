package com.aistudymentor.backend.agent;

import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class AgentIntentClassifier {

    public AgentTaskType classify(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Message cannot be empty"
            );
        }

        String text = message.toLowerCase(Locale.ROOT).trim();

        if (containsAny(
                text,
                "план за учење",
                "план за учење",
                "study plan",
                "raspored za ucenje",
                "plan za ucenje"
        )) {
            return AgentTaskType.GENERATE_STUDY_PLAN;
        }

        if (containsAny(
                text,
                "квиз",
                "тестирај ме",
                "провери го моето знаење",
                "quiz",
                "testiraj me",
                "napravi test"
        )) {
            return AgentTaskType.GENERATE_QUIZ;
        }

        if (containsAny(
                text,
                "што треба да повторам",
                "што да учам",
                "препораки",
                "слаби теми",
                "recommendations",
                "sto da ucam",
                "sto treba da povtoram"
        )) {
            return AgentTaskType.COACH_RECOMMENDATIONS;
        }

        return AgentTaskType.TUTOR_QUESTION;
    }

    private boolean containsAny(
            String text,
            String... keywords
    ) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }

        return false;
    }
}
