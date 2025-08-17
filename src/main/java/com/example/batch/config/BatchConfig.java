package com.example.batch.config;

import com.example.batch.model.User;
import com.example.batch.processor.UserItemProcessor;
import com.example.batch.reader.config.CsvPartitionReader;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.job.builder.FlowBuilder;
import org.springframework.batch.core.job.flow.Flow;
import org.springframework.batch.core.job.flow.support.SimpleFlow;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;

@Configuration
@EnableBatchProcessing
public class BatchConfig {

    private final JobBuilderFactory jobBuilderFactory;
    private final StepBuilderFactory stepBuilderFactory;

    public BatchConfig(JobBuilderFactory jobBuilderFactory,
                       StepBuilderFactory stepBuilderFactory) {
        this.jobBuilderFactory = jobBuilderFactory;
        this.stepBuilderFactory = stepBuilderFactory;
    }

    @Bean
    public ItemProcessor<User, User> processor() {
        return new UserItemProcessor();
    }

    @Bean
    public ItemWriter<User> writer() {
        return items -> items.forEach(System.out::println);
    }

    @Bean
    public Step step1() {
        return stepBuilderFactory.get("step1")
                .<User, User>chunk(10)
                .reader(CsvPartitionReader.reader("src/main/resources/input/users.csv", 1, 50))
                .processor(processor())
                .writer(writer())
                .build();
    }

    @Bean
    public Step step2() {
        return stepBuilderFactory.get("step2")
                .<User, User>chunk(10)
                .reader(CsvPartitionReader.reader("src/main/resources/input/users.csv", 51, 50))
                .processor(processor())
                .writer(writer())
                .build();
    }

    @Bean
    public Job splitJob() {
        Flow flow1 = new FlowBuilder<SimpleFlow>("flow1").start(step1()).build();
        Flow flow2 = new FlowBuilder<SimpleFlow>("flow2").start(step2()).build();

        return jobBuilderFactory.get("splitJob")
                .start(new FlowBuilder<SimpleFlow>("splitFlow")
                        .split(new SimpleAsyncTaskExecutor())
                        .add(flow1, flow2)
                        .build())
                .end()
                .build();
    }
}
