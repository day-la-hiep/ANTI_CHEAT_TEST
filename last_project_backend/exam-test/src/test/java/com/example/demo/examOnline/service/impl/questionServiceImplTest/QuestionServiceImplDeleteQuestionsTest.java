package com.example.demo.examOnline.service.impl.questionServiceImplTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.InvalidDataAccessApiUsageException;

import com.example.demo.examOnline.domain.QuestionsBank;
import com.example.demo.examOnline.domain.enums.DifficultyLevel;

/**
 * {@link com.example.demo.examOnline.service.impl.QuestionServiceImpl#deleteQuestions deleteQuestions}
 * — ma trận ý tưởng (bổ sung ngoài test đã automation):
 * <ul>
 *   <li><b>Ràng buộc FK:</b> câu đang được {@code exam_questions} tham chiếu có thể không xoá được (DB
 *       chặn) hoặc cascade tùy schema — cần test tích hợp riêng nếu nghiệp vụ yêu cầu.</li>
 *   <li><b>Trùng id trong list:</b> cùng id hai lần — thường vẫn xoá đúng một bản ghi (idempotent về
 *       kết quả).</li>
 *   <li><b>Song song / lỗi DB:</b> timeout, connection — thường không unit test ở đây.</li>
 * </ul>
 */
@DisplayName("QuestionServiceImpl — deleteQuestions")
class QuestionServiceImplDeleteQuestionsTest extends QuestionServiceImplTestBase {

    @Test
    @DisplayName("[TC_32] DB chỉ còn lại các câu không nằm trong list xoá")
    void deletesOnlyTargetedQuestions() {
        QuestionsBank q1 = persistQuestion("Q1 " + System.nanoTime(), DifficultyLevel.EASY,
                "Toán", savedTeacher, List.of("a", "b"));
        QuestionsBank q2 = persistQuestion("Q2 " + System.nanoTime(), DifficultyLevel.EASY,
                "Toán", savedTeacher, List.of("c"));
        QuestionsBank q3 = persistQuestion("Q3 " + System.nanoTime(), DifficultyLevel.EASY,
                "Toán", savedTeacher, List.of("d"));

        long questionsBefore = questionRepository.count();
        long answersBefore = countAnswersInDb();

        questionService.deleteQuestions(List.of(q1.getQuestionId(), q2.getQuestionId()));

        entityManager.flush();
        entityManager.clear();

        assertThat(questionRepository.findById(q1.getQuestionId())).isEmpty();
        assertThat(questionRepository.findById(q2.getQuestionId())).isEmpty();
        assertThat(questionRepository.findById(q3.getQuestionId())).isPresent();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore - 2);
        assertThat(countAnswersInDb()).isEqualTo(answersBefore - 3);
    }

    @Test
    @DisplayName("[TC_33] list rỗng → không xoá gì, count không đổi")
    void emptyIdList_doesNotDeleteAnything() {
        persistQuestion("Giữ lại " + System.nanoTime(), DifficultyLevel.EASY,
                "Toán", savedTeacher, List.of("x"));
        long questionsBefore = questionRepository.count();
        long answersBefore = countAnswersInDb();

        questionService.deleteQuestions(List.of());

        entityManager.flush();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore);
        assertThat(countAnswersInDb()).isEqualTo(answersBefore);
    }

    @Test
    @DisplayName("[TC_34] list null → InvalidDataAccessApiUsageException (Spring Data: ids must not be null)")
    void nullIdList_throwsFromDataLayer() {
        assertThatThrownBy(() -> questionService.deleteQuestions(null))
                .isInstanceOf(InvalidDataAccessApiUsageException.class)
                .hasMessageContaining("null");
    }

    @Test
    @DisplayName("[TC_35] chỉ id không tồn tại → không lỗi, DB không đổi số bản ghi")
    void onlyNonExistentIds_noRowsRemoved() {
        persistQuestion("Còn " + System.nanoTime(), DifficultyLevel.EASY,
                "Toán", savedTeacher, List.of("a"));
        long questionsBefore = questionRepository.count();

        questionService.deleteQuestions(List.of(9_999_991, 9_999_992));

        entityManager.flush();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore);
    }

    @Test
    @DisplayName("[TC_36] trùng id trong list → vẫn xoá đúng một câu")
    void duplicateIdsInList_deletesSingleQuestion() {
        QuestionsBank q = persistQuestion("Một câu " + System.nanoTime(), DifficultyLevel.EASY,
                "Toán", savedTeacher, List.of("a", "b"));
        int id = q.getQuestionId();
        long questionsBefore = questionRepository.count();
        long answersBefore = countAnswersInDb();

        questionService.deleteQuestions(List.of(id, id));

        entityManager.flush();
        entityManager.clear();
        assertThat(questionRepository.findById(id)).isEmpty();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore - 1);
        assertThat(countAnswersInDb()).isEqualTo(answersBefore - 2);
    }

    @Test
    @DisplayName("[TC_37] một id hợp lệ + một id không tồn tại → chỉ bản ghi hợp lệ bị xoá")
    void mixExistingAndMissingIds_deletesOnlyExisting() {
        QuestionsBank q = persistQuestion("Có " + System.nanoTime(), DifficultyLevel.EASY,
                "Toán", savedTeacher, List.of("z"));
        long questionsBefore = questionRepository.count();

        questionService.deleteQuestions(List.of(q.getQuestionId(), 9_999_993));

        entityManager.flush();
        assertThat(questionRepository.findById(q.getQuestionId())).isEmpty();
        assertThat(questionRepository.count()).isEqualTo(questionsBefore - 1);
    }

    @Test
    @DisplayName("[TC_38] xoá một câu (single id)")
    void deletesSingleQuestionById() {
        QuestionsBank q = persistQuestion("Solo " + System.nanoTime(), DifficultyLevel.MEDIUM,
                "Lý", savedTeacher, List.of("1"));
        long before = questionRepository.count();

        questionService.deleteQuestions(List.of(q.getQuestionId()));

        entityManager.flush();
        assertThat(questionRepository.findById(q.getQuestionId())).isEmpty();
        assertThat(questionRepository.count()).isEqualTo(before - 1);
    }
}
