package com.onlyswapx.skill.infrastructure;

import com.onlyswapx.skill.domain.Skill;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    List<Skill> findByUserId(Long userId);
    List<Skill> findBySkillType(Skill.SkillType skillType);
    List<Skill> findByUserIdAndSkillType(Long userId, Skill.SkillType skillType);

    Page<Skill> findAll(Pageable pageable);
    Page<Skill> findBySkillType(Skill.SkillType skillType, Pageable pageable);
    Page<Skill> findByCategory(String category, Pageable pageable);
    Page<Skill> findBySkillTypeAndCategory(Skill.SkillType skillType, String category, Pageable pageable);

    @Query("SELECT s FROM Skill s WHERE s.user.id <> :userId")
    Page<Skill> findAllExcludingUser(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT s FROM Skill s WHERE s.user.id <> :userId AND s.skillType = :skillType")
    Page<Skill> findBySkillTypeExcludingUser(@Param("skillType") Skill.SkillType skillType, @Param("userId") Long userId, Pageable pageable);

    @Query("SELECT s FROM Skill s WHERE s.user.id <> :userId AND s.category = :category")
    Page<Skill> findByCategoryExcludingUser(@Param("category") String category, @Param("userId") Long userId, Pageable pageable);

    @Query("SELECT s FROM Skill s WHERE s.user.id <> :userId AND s.skillType = :skillType AND s.category = :category")
    Page<Skill> findBySkillTypeAndCategoryExcludingUser(@Param("skillType") Skill.SkillType skillType, @Param("category") String category, @Param("userId") Long userId, Pageable pageable);

    @Query("SELECT COUNT(s) FROM Skill s WHERE s.skillType = 'WANT' AND s.category = :category")
    long countWantsByCategory(@Param("category") String category);

    @Query("SELECT COUNT(s) FROM Skill s WHERE s.skillType = 'OFFER' AND s.category = :category")
    long countOffersByCategory(@Param("category") String category);

    @Modifying
    @Query(value = "DELETE FROM skills s WHERE s.user_id = :userId", nativeQuery = true)
    int deleteByUserIdHard(@Param("userId") Long userId);
}
