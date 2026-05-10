package com.example.demo.examOnline.service.impl.questionServiceImplTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.InvalidDataAccessApiUsageException;

import com.example.demo.examOnline.domain.Answer;
import com.example.demo.examOnline.domain.QuestionsBank;
import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.dto.request.AddQuestionRequest;

/**
 * {@link com.example.demo.examOnline.service.impl.QuestionServiceImpl#addQuestion addQuestion} —
 * tách riêng khỏi các nhóm test khác.
 *
 * <p><b>Ma trận ý tưởng (phần còn lại nên ghi nhận trong backlog / đặc tả):</b></p>
 * <ul>
 *   <li><b>Đã có test:</b> trùng nội dung; GV không tồn tại; thêm OK nhiều đáp án; đáp án rỗng;
 *       {@code answer == null} (NPE); {@code teacherId == null}; trùng nội dung được kiểm tra trước GV.</li>
 *   <li><b>Chưa automation (phụ thuộc DB/quy ước):</b> {@code questionText} null/rỗng/khoảng trắng;
 *       {@code questionType}/{@code difficultyLevel}/{@code subjectName} null; user không phải TEACHER;
 *       độ dài tối đa; trùng sau trim Unicode; một đáp án; đáp án trùng chữ.</li>
 * </ul>
 */
@DisplayName("QuestionServiceImpl — addQuestion")
class QuestionServiceImplAddQuestionTest extends QuestionServiceImplTestBase {

    /**
     * <b>TC_AddQuestion_01</b> — Trùng nội dung câu hỏi → service ném {@link IllegalArgumentException},
     * không có INSERT mới vào DB.
     */
    @Test
    @DisplayName("[TC_AddQuestion_01] addQuestion — trùng nội dung → IllegalArgumentException, DB không tăng record")
    void whenDuplicateText_throwsAndDoesNotInsert() {
        QuestionsBank existing = persistQuestion("Câu trùng",
                DifficultyLevel.MEDIUM, "Toán", savedTeacher, List.of("A", "B"));
        long questionsBefore = questionRepository.count();
        long answersBefore = countAnswersInDb();

        AddQuestionRequest request = createValidAddQuestionRequest();
        request.setQuestionText(existing.getQuestionText());

        assertThatThrownBy(() -> questionService.addQuestion(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đã tồn tại");

        entityManager.flush();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore);
        assertThat(countAnswersInDb()).isEqualTo(answersBefore);
    }

    /**
     * <b>TC_AddQuestion_02</b> — {@code teacherId} không tồn tại → ném {@link RuntimeException}, không INSERT.
     */
    @Test
    @DisplayName("[TC_AddQuestion_02] addQuestion — teacherId không tồn tại → RuntimeException, DB không tăng record")
    void whenTeacherMissing_throwsAndDoesNotInsert() {
        long questionsBefore = questionRepository.count();
        AddQuestionRequest request = createValidAddQuestionRequest();
        request.setQuestionText("Câu hỏi không có GV " + System.nanoTime());
        request.setTeacherId(987654321);

        assertThatThrownBy(() -> questionService.addQuestion(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("giáo viên");

        entityManager.flush();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore);
    }

    /**
     * <b>TC_AddQuestion_03</b> — Thêm thành công: DB có thêm 1 câu hỏi và đúng số đáp án; đáp án đầu = đúng.
     */
    @Test
    @DisplayName("[TC_AddQuestion_03] addQuestion — thành công: DB lưu 1 câu hỏi, đáp án đầu = đúng, các đáp án sau = sai")
    void successfullyInsertsQuestionAndAnswers() {
        long questionsBefore = questionRepository.count();
        long answersBefore = countAnswersInDb();

        AddQuestionRequest request = createValidAddQuestionRequest();
        request.setQuestionText("Câu hỏi mới " + System.nanoTime());
        request.setAnswer(List.of("Đáp án đúng", "Đáp án sai 1", "Đáp án sai 2"));

        questionService.addQuestion(request);

        entityManager.flush();
        entityManager.clear();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore + 1);
        assertThat(countAnswersInDb()).isEqualTo(answersBefore + 3);

        QuestionsBank inserted = questionRepository
                .findAll().stream()
                .filter(q -> q.getQuestionText().equals(request.getQuestionText()))
                .findFirst()
                .orElseThrow();
        QuestionsBank reloaded = questionRepository.findByIdWithAnswers(inserted.getQuestionId()).orElseThrow();
        assertThat(reloaded.getDifficultyLevel()).isEqualTo(DifficultyLevel.HARD);
        assertThat(reloaded.getSubjectName()).isEqualTo("Toán");
        assertThat(reloaded.getTeacher().getUserId()).isEqualTo(savedTeacher.getUserId());
        assertThat(reloaded.getAnswers()).hasSize(3);
        assertThat(reloaded.getAnswers().stream().filter(Answer::getIsCorrect).count()).isEqualTo(1L);
        assertThat(reloaded.getAnswers().get(0).getIsCorrect()).isTrue();
    }

    /**
     * <b>TC_AddQuestion_04</b> — Cho phép thêm câu hỏi không có đáp án (theo đặc tả hiện tại của service).
     */
    @Test
    @DisplayName("[TC_AddQuestion_04] addQuestion — danh sách đáp án rỗng vẫn lưu được câu hỏi vào DB")
    void emptyAnswerList_stillInserts() {
        long questionsBefore = questionRepository.count();
        long answersBefore = countAnswersInDb();

        AddQuestionRequest request = createValidAddQuestionRequest();
        request.setQuestionText("Câu không đáp án " + System.nanoTime());
        request.setAnswer(Collections.emptyList());

        questionService.addQuestion(request);

        entityManager.flush();
        entityManager.clear();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore + 1);
        assertThat(countAnswersInDb()).isEqualTo(answersBefore);
    }

    /**
     * <b>TC_AddQuestion_05</b> — {@code answer == null}: service gọi {@code request.getAnswer().size()} →
     * {@link NullPointerException} (hành vi hiện tại — nếu sau này validate sớm, đổi expected).
     */
    @Test
    @DisplayName("[TC_AddQuestion_05] addQuestion — answer null → NullPointerException (API chưa null-safe)")
    void whenAnswerIsNull_throwsNullPointerException() {
        AddQuestionRequest request = createValidAddQuestionRequest();
        request.setQuestionText("Câu answer null " + System.nanoTime());
        request.setAnswer(null);

        assertThatThrownBy(() -> questionService.addQuestion(request))
                .isInstanceOf(NullPointerException.class);
    }

    /**
     * <b>TC_AddQuestion_06</b> — {@code teacherId == null}: lớp persistence ném
     * {@link InvalidDataAccessApiUsageException} (root: id must not be null).
     */
    @Test
    @DisplayName("[TC_AddQuestion_06] addQuestion — teacherId null → InvalidDataAccessApiUsageException")
    void whenTeacherIdIsNull_throwsFromDataLayer() {
        AddQuestionRequest request = createValidAddQuestionRequest();
        request.setQuestionText("Câu teacher null " + System.nanoTime());
        request.setTeacherId(null);

        assertThatThrownBy(() -> questionService.addQuestion(request))
                .isInstanceOf(InvalidDataAccessApiUsageException.class)
                .hasMessageContaining("null");
    }

    /**
     * <b>TC_AddQuestion_07</b> — Thứ tự kiểm tra: trùng {@code questionText} được xử lý trước khi tra cứu GV —
     * dù {@code teacherId} không hợp lệ vẫn ra {@link IllegalArgumentException} trùng câu.
     */
    @Test
    @DisplayName("[TC_AddQuestion_07] addQuestion — trùng text được báo trước lỗi teacherId sai")
    void duplicateQuestionText_checkedBeforeTeacherLookup() {
        QuestionsBank existing = persistQuestion("Câu trùng thứ tự " + System.nanoTime(),
                DifficultyLevel.EASY, "Toán", savedTeacher, List.of("x"));

        AddQuestionRequest request = createValidAddQuestionRequest();
        request.setQuestionText(existing.getQuestionText());
        request.setTeacherId(999_888_777);

        assertThatThrownBy(() -> questionService.addQuestion(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đã tồn tại");
    }
}
