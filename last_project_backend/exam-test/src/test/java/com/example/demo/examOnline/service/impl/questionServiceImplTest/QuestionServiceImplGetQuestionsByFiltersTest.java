package com.example.demo.examOnline.service.impl.questionServiceImplTest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import com.example.demo.examOnline.domain.QuestionsBank;
import com.example.demo.examOnline.domain.enums.DifficultyLevel;
import com.example.demo.examOnline.dto.response.QuestionResponse;

/**
 * {@link com.example.demo.examOnline.service.impl.QuestionServiceImpl#getQuestionsByFilters}.
 *
 * <p><b>Ma trận testcase (JPQL: mỗi tham số null = bỏ lọc theo trường đó):</b></p>
 * <ul>
 *   <li><b>Cả 3 null:</b> lấy mọi câu (theo phân trang) — TC_GetList_08.</li>
 *   <li><b>Chỉ level / chỉ subject / chỉ teacherName:</b> lọc đúng một chiều — TC_GetList_09–11.</li>
 *   <li><b>Kết hợp 2–3 điều kiện:</b> AND — TC_05 (đủ 3), có thể thêm biến thể 2 điều kiện.</li>
 *   <li><b>Không khớp:</b> trang rỗng, totalElements = 0 — TC_06.</li>
 *   <li><b>{@code teacher == null}:</b> DTO {@code teacherName == null} — TC_07; lọc theo
 *       {@code teacherName} cụ thể thường <i>không</i> trả câu không GV (JOIN + so khớc tên) — TC_GetList_12.</li>
 *   <li><b>Phân trang:</b> {@code page/size}, tổng phần tử, trang 2 — TC_GetList_13.</li>
 *   <li><b>Sắp xếp:</b> {@link PageRequest} kèm {@code Sort} (nếu nghiệp vụ cần thứ tự cố định).</li>
 *   <li><b>Subject / tên GV:</b> so khớp <i>đúng chuỗi</i> (không LIKE); phân biệt hoa thường tùy DB/collation.</li>
 *   <li><b>Câu không đáp án:</b> map {@code answers} rỗng — TC_GetList_14.</li>
 *   <li><b>DISTINCT + fetch answers:</b> không trùng dòng khi nhiều answer (hành vi query).</li>
 * </ul>
 */
@DisplayName("QuestionServiceImpl — getQuestionsByFilters")
class QuestionServiceImplGetQuestionsByFiltersTest extends QuestionServiceImplTestBase {

    @Test
    @DisplayName("[TC_08] map đúng tên GV và cờ isCorrect từng đáp án")
    void mapsTeacherAndAnswers() {
        QuestionsBank persisted = persistQuestion("Câu Lý 1",
                DifficultyLevel.EASY, "Lý", savedTeacher, List.of("A", "B"));

        Page<QuestionResponse> page = questionService.getQuestionsByFilters(
                DifficultyLevel.EASY, "Lý", savedTeacher.getFullName(), PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(1);
        QuestionResponse first = page.getContent().get(0);
        assertThat(first.getQuestionId()).isEqualTo(persisted.getQuestionId());
        assertThat(first.getTeacherName()).isEqualTo(savedTeacher.getFullName());
        assertThat(first.getAnswers()).hasSize(2);
        assertThat(first.getAnswers().get(0).isCorrect()).isTrue();
        assertThat(first.getAnswers().get(1).isCorrect()).isFalse();
    }

    @Test
    @DisplayName("[TC_09] không có dữ liệu khớp → trang rỗng")
    void noMatch_returnsEmptyPage() {
        Page<QuestionResponse> page = questionService.getQuestionsByFilters(
                DifficultyLevel.MEDIUM, "Một-môn-không-tồn-tại", null, PageRequest.of(0, 5));
        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }

    @Test
    @DisplayName("[TC_10] câu hỏi không gắn GV → teacherName trả về null")
    void nullTeacher_mapsToNullTeacherName() {
        persistQuestion("Câu không GV " + System.nanoTime(),
                DifficultyLevel.HARD, "Anh", null, Collections.emptyList());

        Page<QuestionResponse> page = questionService.getQuestionsByFilters(
                DifficultyLevel.HARD, "Anh", null, PageRequest.of(0, 10));

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getTeacherName()).isNull();
    }

    @Test
    @DisplayName("[TC_11] level, subject, teacherName đều null → trả về cả câu đã seed (trong page)")
    void allFiltersNull_returnsQuestions() {
        persistQuestion("All null filter " + System.nanoTime(),
                DifficultyLevel.MEDIUM, "Hóa", savedTeacher, List.of("x"));

        Page<QuestionResponse> page = questionService.getQuestionsByFilters(
                null, null, null, PageRequest.of(0, 20));

        assertThat(page.getTotalElements()).isGreaterThanOrEqualTo(1);
        assertThat(page.getContent()).isNotEmpty();
    }

    @Test
    @DisplayName("[TC_12] chỉ lọc theo độ khó")
    void onlyDifficultyLevel_filters() {
        persistQuestion("Chỉ EASY " + System.nanoTime(),
                DifficultyLevel.EASY, "GDCD", savedTeacher, List.of("a"));
        persistQuestion("Chỉ HARD " + System.nanoTime(),
                DifficultyLevel.HARD, "GDCD", savedTeacher, List.of("b"));

        Page<QuestionResponse> page = questionService.getQuestionsByFilters(
                DifficultyLevel.EASY, null, null, PageRequest.of(0, 50));

        assertThat(page.getContent()).extracting(QuestionResponse::getDifficultyLevel)
                .containsOnly(DifficultyLevel.EASY);
    }

    @Test
    @DisplayName("[TC_13] chỉ lọc theo môn (subject)")
    void onlySubject_filters() {
        String only = "Môn riêng " + System.nanoTime();
        persistQuestion("Q1 " + System.nanoTime(), DifficultyLevel.EASY, only, savedTeacher, List.of("1"));
        persistQuestion("Q2 " + System.nanoTime(), DifficultyLevel.HARD, "Khác", savedTeacher, List.of("2"));

        Page<QuestionResponse> page = questionService.getQuestionsByFilters(
                null, only, null, PageRequest.of(0, 20));

        assertThat(page.getContent()).isNotEmpty();
        assertThat(page.getContent()).allMatch(r -> only.equals(r.getSubjectName()));
    }

    @Test
    @DisplayName("[TC_14] chỉ lọc theo tên giáo viên")
    void onlyTeacherName_filters() {
        persistQuestion("Theo GV " + System.nanoTime(),
                DifficultyLevel.MEDIUM, "Tin", savedTeacher, List.of("z"));

        Page<QuestionResponse> page = questionService.getQuestionsByFilters(
                null, null, savedTeacher.getFullName(), PageRequest.of(0, 20));

        assertThat(page.getContent()).isNotEmpty();
        assertThat(page.getContent()).allMatch(r -> savedTeacher.getFullName().equals(r.getTeacherName()));
    }

    @Test
    @DisplayName("[TC_15] lọc theo tên GV → không gồm câu không gắn GV")
    void teacherNameFilter_excludesOrphanTeacherQuestions() {
        persistQuestion("Có GV " + System.nanoTime(),
                DifficultyLevel.EASY, "Môn", savedTeacher, List.of("a"));
        persistQuestion("Không GV " + System.nanoTime(),
                DifficultyLevel.EASY, "Môn", null, List.of("b"));

        Page<QuestionResponse> page = questionService.getQuestionsByFilters(
                null, null, savedTeacher.getFullName(), PageRequest.of(0, 20));

        assertThat(page.getContent()).noneMatch(r -> r.getQuestionText().startsWith("Không GV"));
        assertThat(page.getContent()).anyMatch(r -> r.getQuestionText().startsWith("Có GV"));
    }

    @Test
    @DisplayName("[TC_16] phân trang: size=1 trang 0 chỉ 1 phần tử, totalElements đúng")
    void pagination_respectsPageSize() {
        persistQuestion("P1 " + System.nanoTime(), DifficultyLevel.EASY, "X", savedTeacher, List.of("a"));
        persistQuestion("P2 " + System.nanoTime(), DifficultyLevel.EASY, "X", savedTeacher, List.of("b"));

        Page<QuestionResponse> page0 = questionService.getQuestionsByFilters(
                DifficultyLevel.EASY, "X", null, PageRequest.of(0, 1));
        assertThat(page0.getContent()).hasSize(1);
        assertThat(page0.getTotalElements()).isGreaterThanOrEqualTo(2);

        Page<QuestionResponse> page1 = questionService.getQuestionsByFilters(
                DifficultyLevel.EASY, "X", null, PageRequest.of(1, 1));
        assertThat(page1.getContent()).hasSize(1);
        assertThat(page0.getContent().get(0).getQuestionId())
                .isNotEqualTo(page1.getContent().get(0).getQuestionId());
    }

    @Test
    @DisplayName("[TC_17] câu không có đáp án → DTO answers rỗng")
    void questionWithNoAnswers_mapsEmptyAnswerList() {
        persistQuestion("Không đáp án " + System.nanoTime(),
                DifficultyLevel.MEDIUM, "SH", savedTeacher, Collections.emptyList());

        Page<QuestionResponse> page = questionService.getQuestionsByFilters(
                DifficultyLevel.MEDIUM, "SH", null, PageRequest.of(0, 5));

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getAnswers()).isEmpty();
    }
}
