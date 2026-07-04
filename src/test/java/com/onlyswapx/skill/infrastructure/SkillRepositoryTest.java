package com.onlyswapx.skill.infrastructure;

import com.onlyswapx.AbstractRepositoryTest;
import com.onlyswapx.skill.domain.Skill;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SkillRepositoryTest extends AbstractRepositoryTest {

    @Autowired SkillRepository skillRepository;
    @Autowired UserRepository userRepository;

    private User savedUser;

    @BeforeEach
    void setUp() {
        skillRepository.deleteAll();
        userRepository.deleteAll();
        savedUser = userRepository.save(
                User.builder().email("skill@test.com")
                        .password("hash").fullName("Skill User").build());
    }

    private Skill buildSkill(Skill.SkillType type, String name) {
        return Skill.builder().user(savedUser).name(name)
                .skillType(type).build();
    }

    @Test
    @DisplayName("Should return skills when user has skills")
    void shouldReturnSkillsWhenUserHasSkills() {
        skillRepository.save(buildSkill(Skill.SkillType.OFFER, "Java"));
        skillRepository.save(buildSkill(Skill.SkillType.WANT, "Python"));

        List<Skill> skills = skillRepository.findByUserId(savedUser.getId());

        assertThat(skills).hasSize(2);
    }

    @Test
    @DisplayName("Should return empty when user has no skills")
    void shouldReturnEmptyWhenUserHasNoSkills() {
        List<Skill> skills = skillRepository.findByUserId(savedUser.getId());
        assertThat(skills).isEmpty();
    }

    @Test
    @DisplayName("Should return only offered skills when filtered by type")
    void shouldReturnOnlyOfferedSkillsWhenFilteredByType() {
        skillRepository.save(buildSkill(Skill.SkillType.OFFER, "Java"));
        skillRepository.save(buildSkill(Skill.SkillType.WANT, "Python"));

        List<Skill> offered = skillRepository.findBySkillType(Skill.SkillType.OFFER);

        assertThat(offered).hasSize(1);
        assertThat(offered.get(0).getName()).isEqualTo("Java");
    }

    @Test
    @DisplayName("Should return skill when filtered by user and type")
    void shouldReturnSkillWhenFilteredByUserAndType() {
        skillRepository.save(buildSkill(Skill.SkillType.OFFER, "Java"));
        skillRepository.save(buildSkill(Skill.SkillType.WANT, "Python"));

        List<Skill> result = skillRepository.findByUserIdAndSkillType(
                savedUser.getId(), Skill.SkillType.OFFER);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSkillType()).isEqualTo(Skill.SkillType.OFFER);
    }
}