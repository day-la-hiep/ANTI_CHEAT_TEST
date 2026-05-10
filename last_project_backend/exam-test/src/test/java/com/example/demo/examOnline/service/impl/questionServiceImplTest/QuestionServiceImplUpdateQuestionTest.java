package com.example.demo.examOnline.service.impl.questionServiceImplTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.example.demo.examOnline.domain.Answer;
import com.example.demo.examOnline.domain.QuestionsBank;
import com.example.demo.examOnline.domain.User;
import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.domain.enums.QuestionType;
import com.example.demo.examOnline.domain.enums.RoleName;
import com.example.demo.examOnline.dto.request.AddQuestionRequest;

/**
 * {@link com.example.demo.examOnline.service.impl.QuestionServiceImpl#updateQuestionWithFetch}.
 *
 * <p><b>Ma trận testcase (đã automation + ý tưởng thêm):</b></p>
 * <ul>
 *   <li><b>Thiếu thực thể:</b> {@code questionId} không tồn tại (TC_08).</li>
 *   <li><b>Trùng nội dung:</b> text trùng <i>câu khác</i> (TC_09); <i>giữ đúng text hiện tại</i> của
 *       chính câu đó phải được phép (TC_15b).</li>
 *   <li><b>Giáo viên:</b> {@code teacherId} không tồn tại (TC_10); {@code teacherId == null} giữ GV
 *       cũ (TC_12); đổi sang GV khác hợp lệ (TC_15c).</li>
 *   <li><b>Patch từng trường:</b> chỉ độ khó (TC_13); chỉ loại câu (TC_15d); chỉ môn (TC_15e);
 *       không gửi trường nào → no-op có thể kiểm tra nếu cần.</li>
 *   <li><b>Đáp án:</b> thay full list, đáp án đầu = đúng (TC_11); {@code answer == null} giữ cũ (TC_14);
 *       list rỗng giữ cũ (TC_15); một đáp án; phần tử null trong list (DB/bean validation).</li>
 *   <li><b>Đầu vào API:</b> {@code request == null} (TC_15f); {@code questionId == null} → không tìm thấy
 *       câu (TC_15g, hành vi hiện tại giống id không tồn tại).</li>
 *   <li><b>Thứ tự / giao dịch:</b> lỗi sau khi load entity → tx rollback (đã có slice {@code @Transactional}).</li>
 *   <li><b>FK / nghiệp vụ:</b> câu đang gắn đề thi — có cần chặn update hay không (đặc tả riêng).</li>
 * </ul>
 */
@DisplayName("QuestionServiceImpl — updateQuestionWithFetch")
class QuestionServiceImplUpdateQuestionTest extends QuestionServiceImplTestBase {

    @Test
    @DisplayName("[TC_18] id không tồn tại → RuntimeException, DB không thay đổi")
    void whenQuestionNotFound_throws() {
        long questionsBefore = questionRepository.count();

        assertThatThrownBy(() -> questionService.updateQuestionWithFetch(987654, createValidAddQuestionRequest()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Không tìm thấy câu hỏi");

        entityManager.flush();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore);
    }

    @Test
    @DisplayName("[TC_19] text trùng với câu khác → IllegalArgumentException, không update")
    void whenDuplicateText_throwsAndKeepsOriginal() {
        QuestionsBank q1 = persistQuestion("Câu A " + System.nanoTime(),
                DifficultyLevel.EASY, "Toán", savedTeacher, List.of("a", "b"));
        QuestionsBank q2 = persistQuestion("Câu B " + System.nanoTime(),
                DifficultyLevel.EASY, "Toán", savedTeacher, List.of("c", "d"));

        AddQuestionRequest update = createValidAddQuestionRequest();
        update.setQuestionText(q1.getQuestionText());

        assertThatThrownBy(() -> questionService.updateQuestionWithFetch(q2.getQuestionId(), update))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đã tồn tại");

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findById(q2.getQuestionId()).orElseThrow();
        assertThat(reloaded.getQuestionText()).isEqualTo(q2.getQuestionText());
    }

    @Test
    @DisplayName("[TC_20] teacherId không tồn tại → RuntimeException, không update")
    void whenTeacherMissing_throwsAndDoesNotUpdate() {
        QuestionsBank q = persistQuestion("Câu cũ " + System.nanoTime(),
                DifficultyLevel.EASY, "Toán", savedTeacher, List.of("a", "b"));

        AddQuestionRequest update = createValidAddQuestionRequest();
        update.setTeacherId(123456789);
        update.setQuestionText("Sẽ không được lưu");

        assertThatThrownBy(() -> questionService.updateQuestionWithFetch(q.getQuestionId(), update))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("giáo viên");

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findById(q.getQuestionId()).orElseThrow();
        assertThat(reloaded.getQuestionText()).isEqualTo(q.getQuestionText());
    }

    @Test
    @DisplayName("[TC_21] update text/độ khó/môn/đáp án; đáp án đầu mới = đúng")
    void updatesFieldsAndReplacesAnswers() {
        QuestionsBank q = persistQuestion("Cũ text",
                DifficultyLevel.MEDIUM, "Cũ-môn", savedTeacher, List.of("Cũ A", "Cũ B"));
        long answersBefore = countAnswersInDb();

        AddQuestionRequest update = createValidAddQuestionRequest();
        update.setQuestionText("Mới text " + System.nanoTime());
        update.setDifficultyLevel(DifficultyLevel.EASY);
        update.setSubjectName("Hóa");
        update.setAnswer(List.of("Đáp án 1", "Đáp án 2", "Đáp án 3"));

        questionService.updateQuestionWithFetch(q.getQuestionId(), update);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findByIdWithAnswers(q.getQuestionId()).orElseThrow();
        assertThat(reloaded.getQuestionText()).isEqualTo(update.getQuestionText());
        assertThat(reloaded.getDifficultyLevel()).isEqualTo(DifficultyLevel.EASY);
        assertThat(reloaded.getSubjectName()).isEqualTo("Hóa");
        assertThat(reloaded.getAnswers()).hasSize(3);
        assertThat(reloaded.getAnswers().stream().filter(Answer::getIsCorrect).count()).isEqualTo(1L);
        assertThat(countAnswersInDb()).isEqualTo(answersBefore - 2 + 3);
    }

    @Test
    @DisplayName("[TC_22] teacherId null → DB không đổi giáo viên")
    void nullTeacherId_doesNotChangeTeacher() {
        QuestionsBank q = persistQuestion("Giữ GV " + System.nanoTime(),
                DifficultyLevel.EASY, "Toán", savedTeacher, List.of("a", "b"));
        Integer originalTeacherId = q.getTeacher().getUserId();

        AddQuestionRequest update = createValidAddQuestionRequest();
        update.setTeacherId(null);
        update.setQuestionText("Đổi text " + System.nanoTime());

        questionService.updateQuestionWithFetch(q.getQuestionId(), update);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findById(q.getQuestionId()).orElseThrow();
        assertThat(reloaded.getTeacher().getUserId()).isEqualTo(originalTeacherId);
        assertThat(reloaded.getQuestionText()).isEqualTo(update.getQuestionText());
    }

    @Test
    @DisplayName("[TC_23] chỉ gửi độ khó: chỉ độ khó thay đổi trong DB")
    void partialUpdate_onlyDifficulty() {
        QuestionsBank q = persistQuestion("Giữ nội dung " + System.nanoTime(),
                DifficultyLevel.EASY, "Sinh", savedTeacher, List.of("Giữ"));
        String originalText = q.getQuestionText();

        AddQuestionRequest update = new AddQuestionRequest();
        update.setDifficultyLevel(DifficultyLevel.HARD);

        questionService.updateQuestionWithFetch(q.getQuestionId(), update);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findByIdWithAnswers(q.getQuestionId()).orElseThrow();
        assertThat(reloaded.getQuestionText()).isEqualTo(originalText);
        assertThat(reloaded.getQuestionType()).isEqualTo(QuestionType.MULTIPLE_CHOICE);
        assertThat(reloaded.getDifficultyLevel()).isEqualTo(DifficultyLevel.HARD);
        assertThat(reloaded.getSubjectName()).isEqualTo("Sinh");
        assertThat(reloaded.getTeacher().getUserId()).isEqualTo(savedTeacher.getUserId());
        assertThat(reloaded.getAnswers()).hasSize(1);
        assertThat(reloaded.getAnswers().get(0).getAnswerText()).isEqualTo("Giữ");
    }

    @Test
    @DisplayName("[TC_24] answer null → DB giữ nguyên danh sách đáp án")
    void nullAnswerList_preservesExistingAnswers() {
        QuestionsBank q = persistQuestion("Câu giữ đáp án " + System.nanoTime(),
                DifficultyLevel.MEDIUM, "Văn", savedTeacher, List.of("A", "B"));
        long answersBefore = countAnswersInDb();

        AddQuestionRequest update = new AddQuestionRequest();
        update.setQuestionText("Tiêu đề mới " + System.nanoTime());
        update.setAnswer(null);

        questionService.updateQuestionWithFetch(q.getQuestionId(), update);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findByIdWithAnswers(q.getQuestionId()).orElseThrow();
        assertThat(reloaded.getQuestionText()).isEqualTo(update.getQuestionText());
        assertThat(reloaded.getAnswers()).hasSize(2);
        assertThat(countAnswersInDb()).isEqualTo(answersBefore);
    }

    @Test
    @DisplayName("[TC_25] answer rỗng → DB không xoá đáp án cũ")
    void emptyAnswerList_preservesExistingAnswers() {
        QuestionsBank q = persistQuestion("Câu chỉ một đáp án " + System.nanoTime(),
                DifficultyLevel.MEDIUM, "Văn", savedTeacher, List.of("Chỉ một"));
        long answersBefore = countAnswersInDb();

        AddQuestionRequest update = new AddQuestionRequest();
        update.setQuestionText("Tiêu đề khác " + System.nanoTime());
        update.setAnswer(Collections.emptyList());

        questionService.updateQuestionWithFetch(q.getQuestionId(), update);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findByIdWithAnswers(q.getQuestionId()).orElseThrow();
        assertThat(reloaded.getAnswers()).hasSize(1);
        assertThat(reloaded.getAnswers().get(0).getAnswerText()).isEqualTo("Chỉ một");
        assertThat(countAnswersInDb()).isEqualTo(answersBefore);
    }

    @Test
    @DisplayName("[TC_26] giữ nguyên questionText (trùng chính bản thân) + đổi môn → thành công, không báo trùng")
    void sameTextAsSelf_updatesOtherFields() {
        QuestionsBank q = persistQuestion("Text cố định " + System.nanoTime(),
                DifficultyLevel.EASY, "Cũ", savedTeacher, List.of("x"));
        String text = q.getQuestionText();

        AddQuestionRequest update = new AddQuestionRequest();
        update.setQuestionText(text);
        update.setSubjectName("Môn sau update");

        questionService.updateQuestionWithFetch(q.getQuestionId(), update);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findById(q.getQuestionId()).orElseThrow();
        assertThat(reloaded.getQuestionText()).isEqualTo(text);
        assertThat(reloaded.getSubjectName()).isEqualTo("Môn sau update");
    }

    @Test
    @DisplayName("[TC_27] đổi teacherId sang giáo viên khác (hợp lệ) → DB cập nhật")
    void updatesTeacher_whenSecondTeacherExists() {
        User otherTeacher = entityManager.persistAndFlush(User.builder()
                .fullName("GV thứ hai")
                .email("gv2." + System.nanoTime() + "@school.edu")
                .passwordHash("h")
                .roleName(RoleName.TEACHER)
                .build());

        QuestionsBank q = persistQuestion("Đổi GV " + System.nanoTime(),
                DifficultyLevel.EASY, "Toán", savedTeacher, List.of("a"));

        AddQuestionRequest update = new AddQuestionRequest();
        update.setTeacherId(otherTeacher.getUserId());

        questionService.updateQuestionWithFetch(q.getQuestionId(), update);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findById(q.getQuestionId()).orElseThrow();
        assertThat(reloaded.getTeacher().getUserId()).isEqualTo(otherTeacher.getUserId());
    }

    @Test
    @DisplayName("[TC_28] chỉ gửi questionType → chỉ loại câu đổi trong DB")
    void partialUpdate_onlyQuestionType() {
        QuestionsBank q = persistQuestion("Nội dung " + System.nanoTime(),
                DifficultyLevel.EASY, "Sử", savedTeacher, List.of("1"));

        AddQuestionRequest update = new AddQuestionRequest();
        update.setQuestionType(QuestionType.ESSAY);

        questionService.updateQuestionWithFetch(q.getQuestionId(), update);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findById(q.getQuestionId()).orElseThrow();
        assertThat(reloaded.getQuestionType()).isEqualTo(QuestionType.ESSAY);
        assertThat(reloaded.getDifficultyLevel()).isEqualTo(DifficultyLevel.EASY);
        assertThat(reloaded.getSubjectName()).isEqualTo("Sử");
    }

    @Test
    @DisplayName("[TC_29] chỉ gửi subjectName → chỉ môn đổi trong DB")
    void partialUpdate_onlySubjectName() {
        QuestionsBank q = persistQuestion("Câu " + System.nanoTime(),
                DifficultyLevel.HARD, "GDCD", savedTeacher, List.of("a"));

        AddQuestionRequest update = new AddQuestionRequest();
        update.setSubjectName("Âm nhạc");

        questionService.updateQuestionWithFetch(q.getQuestionId(), update);

        entityManager.flush();
        entityManager.clear();
        QuestionsBank reloaded = questionRepository.findById(q.getQuestionId()).orElseThrow();
        assertThat(reloaded.getSubjectName()).isEqualTo("Âm nhạc");
        assertThat(reloaded.getDifficultyLevel()).isEqualTo(DifficultyLevel.HARD);
    }

    @Test
    @DisplayName("[TC_30] request null → NullPointerException")
    void whenRequestIsNull_throws() {
        QuestionsBank q = persistQuestion("Req null " + System.nanoTime(),
                DifficultyLevel.EASY, "Toán", savedTeacher, List.of("a"));
        assertThatThrownBy(() -> questionService.updateQuestionWithFetch(q.getQuestionId(), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("[TC_31] questionId null → RuntimeException Không tìm thấy câu (optional rỗng)")
    void whenQuestionIdIsNull_treatedAsNotFound() {
        assertThatThrownBy(() -> questionService.updateQuestionWithFetch(null, createValidAddQuestionRequest()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Không tìm thấy câu hỏi");
    }
}
