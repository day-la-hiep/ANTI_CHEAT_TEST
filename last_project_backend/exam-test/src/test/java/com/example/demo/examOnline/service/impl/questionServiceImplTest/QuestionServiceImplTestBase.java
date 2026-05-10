package com.example.demo.examOnline.service.impl.questionServiceImplTest;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.extension.TestWatcher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import com.example.demo.examOnline.domain.Answer;
import com.example.demo.examOnline.domain.QuestionsBank;
import com.example.demo.examOnline.domain.User;
import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;
import com.example.demo.examOnline.domain.enums.RoleName;
import com.example.demo.examOnline.dto.request.AddQuestionRequest;
import com.example.demo.examOnline.repository.QuestionRepository;
import com.example.demo.examOnline.repository.UserRepository;
import com.example.demo.examOnline.service.impl.QuestionServiceImpl;

/**
 * Nền chung (H2, rollback, seed, workbook helper) cho mọi test tích hợp {@link QuestionServiceImpl}.
 * Mỗi phương thức service có một lớp test riêng kế thừa lớp này — không cần file test “tổng”.
 */
@DataJpaTest
@Import(QuestionServiceImpl.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:question_service_test;DB_CLOSE_DELAY=-1;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.show-sql=false",
        "spring.cache.type=none",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration"
})
public abstract class QuestionServiceImplTestBase {

    @RegisterExtension
    static final TestWatcher PRINT_PASS_FAIL = new TestWatcher() {
        @Override
        public void testSuccessful(ExtensionContext context) {
            System.out.println("[PASS] " + context.getDisplayName());
        }

        @Override
        public void testFailed(ExtensionContext context, Throwable cause) {
            System.out.println("[FAIL] " + context.getDisplayName());
            if (cause != null) {
                System.out.println("       ↳ " + cause.getClass().getSimpleName() + ": " + cause.getMessage());
            }
        }
    };

    @Autowired
    protected TestEntityManager entityManager;

    @Autowired
    protected QuestionRepository questionRepository;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected QuestionServiceImpl questionService;

    protected User savedTeacher;

    protected long usersCountBefore;
    protected long questionsCountBefore;
    protected long answersCountBefore;

    @BeforeEach
    void baseSetUp() {
        usersCountBefore = userRepository.count();
        questionsCountBefore = questionRepository.count();
        answersCountBefore = countAnswersInDb();

        savedTeacher = entityManager.persistAndFlush(User.builder()
                .fullName("Nguyễn Văn A")
                .email("teacher.a." + System.nanoTime() + "@school.edu")
                .passwordHash("hashed")
                .roleName(RoleName.TEACHER)
                .build());
    }

    @AfterEach
    void baseAfterEach() {
        entityManager.flush();
    }

    protected final long countAnswersInDb() {
        return entityManager.getEntityManager()
                .createQuery("select count(a) from Answer a", Long.class)
                .getSingleResult();
    }

    protected final AddQuestionRequest createValidAddQuestionRequest() {
        AddQuestionRequest request = new AddQuestionRequest();
        request.setQuestionText("Câu hỏi mẫu " + System.nanoTime());
        request.setQuestionType(QuestionType.MULTIPLE_CHOICE);
        request.setDifficultyLevel(DifficultyLevel.HARD);
        request.setSubjectName("Toán");
        request.setTeacherId(savedTeacher.getUserId());
        request.setAnswer(List.of("Đúng", "Sai"));
        return request;
    }

    protected final QuestionsBank persistQuestion(String text, DifficultyLevel level, String subject,
            User teacher, List<String> answerTexts) {
        QuestionsBank question = QuestionsBank.builder()
                .questionText(text)
                .questionType(QuestionType.MULTIPLE_CHOICE)
                .difficultyLevel(level)
                .subjectName(subject)
                .teacher(teacher)
                .answers(new ArrayList<>())
                .build();
        for (int i = 0; i < answerTexts.size(); i++) {
            question.getAnswers().add(Answer.builder()
                    .question(question)
                    .answerText(answerTexts.get(i))
                    .isCorrect(i == 0)
                    .build());
        }
        return entityManager.persistAndFlush(question);
    }

    protected static byte[] workbookWithDataRow(String questionText, String difficulty, String subject,
            String a1, String a2, String a3, String a4) throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Questions");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Question Text");
            Row data = sheet.createRow(1);
            data.createCell(0).setCellValue(questionText);
            data.createCell(1).setCellValue(difficulty);
            data.createCell(2).setCellValue(subject);
            data.createCell(3).setCellValue(a1);
            data.createCell(4).setCellValue(a2);
            data.createCell(5).setCellValue(a3);
            data.createCell(6).setCellValue(a4);
            workbook.write(out);
            return out.toByteArray();
        }
    }

    protected static byte[] workbookWithMissingMiddleRow() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Questions");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Question Text");
            Row first = sheet.createRow(1);
            first.createCell(0).setCellValue("Câu thứ nhất");
            first.createCell(1).setCellValue("EASY");
            first.createCell(2).setCellValue("Môn A");
            first.createCell(3).setCellValue("X");
            Row third = sheet.createRow(3);
            third.createCell(0).setCellValue("Câu thứ hai");
            third.createCell(1).setCellValue("MEDIUM");
            third.createCell(2).setCellValue("Môn B");
            third.createCell(3).setCellValue("Y");
            workbook.write(out);
            return out.toByteArray();
        }
    }
}
