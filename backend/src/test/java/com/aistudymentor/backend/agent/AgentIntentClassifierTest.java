package com.aistudymentor.backend.agent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AgentIntentClassifierTest {

    private AgentIntentClassifier classifier;

    @BeforeEach
    void setUp() {
        classifier = new AgentIntentClassifier();
    }

    @Test
    void recognizesTutorQuestion() {
        assertEquals(
                AgentTaskType.TUTOR_QUESTION,
                classifier.classify("Објасни ми наследување во Java")
        );
    }

    @Test
    void recognizesQuizRequest() {
        assertEquals(
                AgentTaskType.GENERATE_QUIZ,
                classifier.classify("Генерирај квиз за овој предмет")
        );
    }

    @Test
    void recognizesStudyPlanRequest() {
        assertEquals(
                AgentTaskType.GENERATE_STUDY_PLAN,
                classifier.classify("Направи ми план за учење")
        );
    }

    @Test
    void recognizesCoachRecommendations() {
        assertEquals(
                AgentTaskType.COACH_RECOMMENDATIONS,
                classifier.classify("Што треба да повторам?")
        );
    }

    @Test
    void recognizesLatinTransliteration() {
        assertEquals(
                AgentTaskType.GENERATE_STUDY_PLAN,
                classifier.classify("Napravi mi plan za ucenje")
        );
    }

    @Test
    void recognizesEnglishQuizRequest() {
        assertEquals(
                AgentTaskType.GENERATE_QUIZ,
                classifier.classify("Generate a quiz")
        );
    }

    @Test
    void defaultsToTutorForUnknownIntent() {
        assertEquals(
                AgentTaskType.TUTOR_QUESTION,
                classifier.classify("Како функционира полиморфизам?")
        );
    }

    @Test
    void rejectsNullMessage() {
        assertThrows(
                IllegalArgumentException.class,
                () -> classifier.classify(null)
        );
    }

    @Test
    void rejectsBlankMessage() {
        assertThrows(
                IllegalArgumentException.class,
                () -> classifier.classify("   ")
        );
    }
}
