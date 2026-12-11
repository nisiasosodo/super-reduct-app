package com.djarosz.superreductapp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.djarosz.superreductapp.algorithm.DistributedExperimentService;
import com.djarosz.superreductapp.algorithm.GreedySuperReductSolver;
import com.djarosz.superreductapp.csv.DecisionTableCsvExporter;
import com.djarosz.superreductapp.csv.DecisionTableCsvParser;
import com.djarosz.superreductapp.domain.DecisionTableCleaner;
import com.djarosz.superreductapp.partition.HorizontalPartitioner;

@Configuration
public class DomainBeansConfig {

    @Bean
    public DecisionTableCleaner decisionTableCleaner() {
        return new DecisionTableCleaner();
    }

    @Bean
    public DecisionTableCsvParser decisionTableCsvParser(DecisionTableCleaner cleaner) {
        return new DecisionTableCsvParser(cleaner);
    }

    @Bean
    public DecisionTableCsvExporter decisionTableCsvExporter() {
        return new DecisionTableCsvExporter();
    }

    @Bean
    public HorizontalPartitioner horizontalPartitioner() {
        return new HorizontalPartitioner();
    }

    @Bean
    public GreedySuperReductSolver greedySuperReductSolver() {
        return new GreedySuperReductSolver();
    }

    @Bean
    public DistributedExperimentService distributedExperimentService(GreedySuperReductSolver solver) {
        return new DistributedExperimentService(solver);
    }
}