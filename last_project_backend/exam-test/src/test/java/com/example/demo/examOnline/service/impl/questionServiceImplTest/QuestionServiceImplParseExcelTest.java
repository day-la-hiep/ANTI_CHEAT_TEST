package com.example.demo.examOnline.service.impl.questionServiceImplTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.example.demo.examOnline.domain.Answer;
import com.example.demo.examOnline.domain.QuestionsBank;
import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;

@DisplayName("QuestionServiceImpl — parseExcelFile")
class QuestionServiceImplParseExcelTest extends QuestionServiceImplTestBase {

    @Test
    @DisplayName("[TC_39] 1 dòng hợp lệ → DB có 1 câu hỏi mới, đáp án cột 3 = đúng")
    void persistsParsedQuestion() throws Exception {
        long questionsBefore = questionRepository.count();
        long answersBefore = countAnswersInDb();
        String questionText = "Excel câu hỏi? " + System.nanoTime();

        byte[] xlsx = workbookWithDataRow(questionText, "HARD", "Tin học", "Đúng", "Sai", "", "");
        MockMultipartFile file = new MockMultipartFile("file", "import.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new ByteArrayInputStream(xlsx));

        questionService.parseExcelFile(file);

        entityManager.flush();
        entityManager.clear();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore + 1);
        assertThat(countAnswersInDb()).isEqualTo(answersBefore + 2);

        QuestionsBank inserted = questionRepository.findAll().stream()
                .filter(q -> questionText.equals(q.getQuestionText()))
                .findFirst().orElseThrow();
        QuestionsBank reloaded = questionRepository.findByIdWithAnswers(inserted.getQuestionId()).orElseThrow();
        assertThat(reloaded.getDifficultyLevel()).isEqualTo(DifficultyLevel.HARD);
        assertThat(reloaded.getSubjectName()).isEqualTo("Tin học");
        assertThat(reloaded.getQuestionType()).isEqualTo(QuestionType.MULTIPLE_CHOICE);
        assertThat(reloaded.getAnswers()).hasSize(2);
        assertThat(reloaded.getAnswers().get(0).getIsCorrect()).isTrue();
        assertThat(reloaded.getAnswers().get(1).getIsCorrect()).isFalse();
    }

    @Test
    @DisplayName("[TC_40] difficulty không hợp lệ → DB lưu mặc định MEDIUM")
    void invalidDifficulty_savedAsMedium() throws Exception {
        String text = "Q? " + System.nanoTime();
        byte[] xlsx = workbookWithDataRow(text, "NOT_A_LEVEL", "Môn", "A", "", "", "");
        MockMultipartFile file = new MockMultipartFile("file", "import.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new ByteArrayInputStream(xlsx));

        questionService.parseExcelFile(file);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank inserted = questionRepository.findAll().stream()
                .filter(q -> text.equals(q.getQuestionText())).findFirst().orElseThrow();
        assertThat(inserted.getDifficultyLevel()).isEqualTo(DifficultyLevel.MEDIUM);
    }

    @Test
    @DisplayName("[TC_41] chỉ header → DB không có thêm record nào")
    void onlyHeader_insertsNothing() throws Exception {
        long questionsBefore = questionRepository.count();
        long answersBefore = countAnswersInDb();

        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Questions");
            sheet.createRow(0).createCell(0).setCellValue("Question Text");
            wb.write(out);
            MockMultipartFile file = new MockMultipartFile("file", "empty.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    new ByteArrayInputStream(out.toByteArray()));
            questionService.parseExcelFile(file);
        }

        entityManager.flush();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore);
        assertThat(countAnswersInDb()).isEqualTo(answersBefore);
    }

    @Test
    @DisplayName("[TC_42] bỏ qua dòng null → DB có thêm đúng 2 câu")
    void missingRowSkipped_importsOthers() throws Exception {
        long questionsBefore = questionRepository.count();
        byte[] xlsx = workbookWithMissingMiddleRow();
        MockMultipartFile file = new MockMultipartFile("file", "gap.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new ByteArrayInputStream(xlsx));

        questionService.parseExcelFile(file);

        entityManager.flush();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore + 2);
        List<QuestionsBank> all = questionRepository.findAll();
        assertThat(all).extracting(QuestionsBank::getQuestionText).contains("Câu thứ nhất", "Câu thứ hai");
    }

    @Test
    @DisplayName("[TC_43] ô độ khó trống → DB lưu MEDIUM")
    void blankDifficulty_savedAsMedium() throws Exception {
        String text = "Câu? " + System.nanoTime();
        byte[] xlsx = workbookWithDataRow(text, "", "Môn", "A", "", "", "");
        MockMultipartFile file = new MockMultipartFile("file", "blank-diff.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new ByteArrayInputStream(xlsx));

        questionService.parseExcelFile(file);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank inserted = questionRepository.findAll().stream()
                .filter(q -> text.equals(q.getQuestionText())).findFirst().orElseThrow();
        assertThat(inserted.getDifficultyLevel()).isEqualTo(DifficultyLevel.MEDIUM);
    }

    @Test
    @DisplayName("[TC_44] ô câu hỏi kiểu số → DB lưu chuỗi tương ứng (vd \"42.0\")")
    void numericQuestionCell_savedAsString() throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Questions");
            sheet.createRow(0).createCell(0).setCellValue("Question Text");
            Row data = sheet.createRow(1);
            data.createCell(0).setCellValue(42);
            data.createCell(1).setCellValue("EASY");
            data.createCell(2).setCellValue("Toán");
            data.createCell(3).setCellValue("Một");
            wb.write(out);
            MockMultipartFile file = new MockMultipartFile("file", "numeric.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    new ByteArrayInputStream(out.toByteArray()));
            questionService.parseExcelFile(file);
        }

        entityManager.flush();
        entityManager.clear();
        assertThat(questionRepository.findAll())
                .extracting(QuestionsBank::getQuestionText)
                .contains("42.0");
    }

    @Test
    @DisplayName("[TC_45] đủ 4 cột đáp án → chỉ cột Answer 1 được đánh dấu đúng")
    void fourAnswerColumns_onlyFirstIsCorrect() throws Exception {
        String questionText = "Bốn đáp án? " + System.nanoTime();
        byte[] xlsx = workbookWithDataRow(questionText, "MEDIUM", "Môn", "Đúng", "B", "C", "D");
        MockMultipartFile file = new MockMultipartFile("file", "four.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new ByteArrayInputStream(xlsx));

        questionService.parseExcelFile(file);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findAll().stream()
                .filter(q -> questionText.equals(q.getQuestionText()))
                .findFirst()
                .flatMap(q -> questionRepository.findByIdWithAnswers(q.getQuestionId()))
                .orElseThrow();
        assertThat(reloaded.getAnswers()).hasSize(4);
        assertThat(reloaded.getAnswers()).extracting(Answer::getAnswerText)
                .containsExactly("Đúng", "B", "C", "D");
        assertThat(reloaded.getAnswers()).extracting(Answer::getIsCorrect)
                .containsExactly(true, false, false, false);
    }

    @Test
    @DisplayName("[TC_46] độ khó chữ thường easy → DB lưu EASY")
    void lowercaseDifficulty_parsed() throws Exception {
        String text = "Lower? " + System.nanoTime();
        byte[] xlsx = workbookWithDataRow(text, "easy", "Môn", "A", "", "", "");
        MockMultipartFile file = new MockMultipartFile("file", "lower.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new ByteArrayInputStream(xlsx));

        questionService.parseExcelFile(file);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank inserted = questionRepository.findAll().stream()
                .filter(q -> text.equals(q.getQuestionText())).findFirst().orElseThrow();
        assertThat(inserted.getDifficultyLevel()).isEqualTo(DifficultyLevel.EASY);
    }

    @Test
    @DisplayName("[TC_47] ô câu hỏi kiểu boolean → DB lưu \"true\" / \"false\"")
    void booleanQuestionCell_savedAsString() throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Questions");
            sheet.createRow(0).createCell(0).setCellValue("Question Text");
            Row data = sheet.createRow(1);
            data.createCell(0).setCellValue(true);
            data.createCell(1).setCellValue("HARD");
            data.createCell(2).setCellValue("Lý");
            data.createCell(3).setCellValue("X");
            wb.write(out);
            MockMultipartFile file = new MockMultipartFile("file", "bool.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    new ByteArrayInputStream(out.toByteArray()));
            questionService.parseExcelFile(file);
        }

        entityManager.flush();
        entityManager.clear();
        assertThat(questionRepository.findAll())
                .extracting(QuestionsBank::getQuestionText)
                .contains("true");
    }

    @Test
    @DisplayName("[TC_48] ô câu hỏi kiểu công thức → DB lưu chuỗi công thức (getCellFormula)")
    void formulaQuestionCell_savedAsFormulaString() throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Questions");
            sheet.createRow(0).createCell(0).setCellValue("Question Text");
            Row data = sheet.createRow(1);
            data.createCell(0).setCellFormula("1+2");
            data.createCell(1).setCellValue("EASY");
            data.createCell(2).setCellValue("Toán");
            data.createCell(3).setCellValue("Trả lời");
            wb.write(out);
            MockMultipartFile file = new MockMultipartFile("file", "formula.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    new ByteArrayInputStream(out.toByteArray()));
            questionService.parseExcelFile(file);
        }

        entityManager.flush();
        entityManager.clear();
        assertThat(questionRepository.findAll())
                .extracting(QuestionsBank::getQuestionText)
                .contains("1+2");
    }

    @Test
        @DisplayName("[TC_49] file không phải xlsx hợp lệ → NotOfficeXmlFileException")
        void invalidBytes_throwsException() {
        MockMultipartFile file = new MockMultipartFile("file", "corrupt.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new byte[] { 0x50, 0x4b, 0x03, 0x04, 0x00 });
        assertThatThrownBy(() -> questionService.parseExcelFile(file))
                .isInstanceOf(RuntimeException.class); 
        }
}
