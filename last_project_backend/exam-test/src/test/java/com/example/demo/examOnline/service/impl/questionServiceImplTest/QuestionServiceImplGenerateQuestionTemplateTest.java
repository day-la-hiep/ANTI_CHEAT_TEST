package com.example.demo.examOnline.service.impl.questionServiceImplTest;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("QuestionServiceImpl — generateQuestionTemplate")
class QuestionServiceImplGenerateQuestionTemplateTest extends QuestionServiceImplTestBase {

    @Test
    @DisplayName("[TC_50] trả về xlsx hợp lệ, DB không thay đổi record nào")
    void returnsTemplateAndDoesNotTouchDb() throws Exception {
        long questionsBefore = questionRepository.count();
        long answersBefore = countAnswersInDb();
        long usersBefore = userRepository.count();

        byte[] template = questionService.generateQuestionTemplate();

        assertThat(template).isNotEmpty();
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(template))) {
            Sheet sheet = wb.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).contains("Question");
        }

        assertThat(questionRepository.count()).isEqualTo(questionsBefore);
        assertThat(countAnswersInDb()).isEqualTo(answersBefore);
        assertThat(userRepository.count()).isEqualTo(usersBefore);
    }
}
