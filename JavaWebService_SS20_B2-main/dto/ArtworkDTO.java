package com.example.demo.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArtworkDTO {
    private Long id;
    private String title;
    private String description;
    private boolean isPublished;
    private String ownerName;
}