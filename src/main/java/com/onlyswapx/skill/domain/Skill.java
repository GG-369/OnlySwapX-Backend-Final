package com.onlyswapx.skill.domain;

import com.onlyswapx.user.domain.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name= "skills")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Skill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String name;

    private String description;
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SkillType skillType;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(20)")
    private SkillLevel level;

    @Column(columnDefinition = "text")
    private String embeddingJson;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Transient
    public List<Double> getEmbedding() {
        if (embeddingJson == null || embeddingJson.isBlank()) return List.of();
        try {
            String[] parts = embeddingJson.replace("[", "").replace("]", "").split(",");
            List<Double> result = new ArrayList<>(parts.length);
            for (String p : parts) result.add(Double.parseDouble(p.trim()));
            return result;
        } catch (Exception e) {
            return List.of();
        }
    }

    @Transient
    public void setEmbedding(List<Double> embedding) {
        if (embedding == null || embedding.isEmpty()) {
            this.embeddingJson = null;
        } else {
            this.embeddingJson = embedding.toString();
        }
    }

    public enum SkillType { OFFER, WANT }
    public enum SkillLevel { BEGINNER, INTERMEDIATE, ADVANCED }
}
