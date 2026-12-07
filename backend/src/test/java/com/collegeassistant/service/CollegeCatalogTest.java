package com.collegeassistant.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CollegeCatalogTest {
    @Test
    void exposesExpandedCatalogueWithUniqueIdsAndKeepsExistingCollegeIds() {
        var colleges = CollegeCatalog.all();

        assertEquals(18, colleges.size());
        assertEquals(colleges.size(), new HashSet<>(colleges.stream().map(CollegeCatalog.CollegeInfo::id).toList()).size());
        assertEquals("Sreenidhi Institute of Science and Technology", CollegeCatalog.get(1L).name());
        assertEquals("Riverside Institute of Technology", CollegeCatalog.get(2L).name());
        assertTrue(colleges.stream().anyMatch(college -> college.name().equals("Indian Institute of Technology Hyderabad")));
    }
}
