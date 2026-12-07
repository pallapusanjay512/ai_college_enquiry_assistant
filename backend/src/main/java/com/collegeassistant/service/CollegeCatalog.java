package com.collegeassistant.service;

import java.util.List;

public final class CollegeCatalog {
    private static final List<CollegeInfo> COLLEGES = List.of(
        new CollegeInfo(1L, "Sreenidhi Institute of Science and Technology"),
        new CollegeInfo(2L, "Riverside Institute of Technology"),
        new CollegeInfo(3L, "Indian Institute of Technology Hyderabad"),
        new CollegeInfo(4L, "National Institute of Technology Warangal"),
        new CollegeInfo(5L, "University of Hyderabad"),
        new CollegeInfo(6L, "Osmania University"),
        new CollegeInfo(7L, "Jawaharlal Nehru Technological University Hyderabad"),
        new CollegeInfo(8L, "BITS Pilani, Hyderabad Campus"),
        new CollegeInfo(9L, "International Institute of Information Technology Hyderabad"),
        new CollegeInfo(10L, "VNR Vignana Jyothi Institute of Engineering and Technology"),
        new CollegeInfo(11L, "Chaitanya Bharathi Institute of Technology"),
        new CollegeInfo(12L, "Gokaraju Rangaraju Institute of Engineering and Technology"),
        new CollegeInfo(13L, "Indian Institute of Technology Bombay"),
        new CollegeInfo(14L, "Indian Institute of Technology Delhi"),
        new CollegeInfo(15L, "Indian Institute of Technology Madras"),
        new CollegeInfo(16L, "National Institute of Technology Tiruchirappalli"),
        new CollegeInfo(17L, "Vellore Institute of Technology"),
        new CollegeInfo(18L, "SRM Institute of Science and Technology"));

    private CollegeCatalog() {}

    public static List<CollegeInfo> all() { return COLLEGES; }

    public static CollegeInfo get(Long id) {
        return COLLEGES.stream().filter(college -> college.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Select a college from the available list."));
    }

    public record CollegeInfo(Long id, String name) {}
}
