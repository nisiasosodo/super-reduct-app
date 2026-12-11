package com.djarosz.superreductapp.domain;

import java.util.*;

public record DataRow(
        int originalIndex,
        List<String> conditionValues,
        String decision
) {}