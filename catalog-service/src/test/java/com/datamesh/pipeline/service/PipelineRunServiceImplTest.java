package com.datamesh.pipeline.service;

import com.datamesh.events.outbox.domain.AggregateType;
import com.datamesh.events.outbox.service.OutboxEventPublisher;
import com.datamesh.pipeline.domain.PipelineRun;
import com.datamesh.pipeline.domain.RunState;
import com.datamesh.pipeline.repository.PipelineRunRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PipelineRunServiceImplTest {

    @Mock
    private PipelineRunRepository pipelineRunRepository;

    @Mock
    private OutboxEventPublisher outboxEventPublisher;

    private PipelineRunService pipelineRunService;

    @BeforeEach
    void setUp() {
        pipelineRunService = new PipelineRunServiceImpl(pipelineRunRepository, outboxEventPublisher);
    }

    @Test
    void recordEvent_whenRunIdUnknown_createsNewRunStartedAtEventTime() {
        UUID runId = UUID.randomUUID();
        Instant eventTime = Instant.parse("2024-01-01T00:00:00Z");
        when(pipelineRunRepository.findByRunId(runId)).thenReturn(Optional.empty());
        when(pipelineRunRepository.save(any(PipelineRun.class))).thenAnswer(inv -> {
            PipelineRun saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        PipelineRun run = pipelineRunService.recordEvent("ns", "etl-job", runId, RunState.STARTED, eventTime, null);

        assertThat(run.getJobNamespace()).isEqualTo("ns");
        assertThat(run.getState()).isEqualTo(RunState.STARTED);
        assertThat(run.getStartedAt()).isEqualTo(eventTime);
        assertThat(run.getEndedAt()).isNull();
        verify(outboxEventPublisher).enqueue(eq(AggregateType.PIPELINE), any(UUID.class), eq("PIPELINE_RUN_STARTED"), any());
    }

    @Test
    void recordEvent_whenRunAlreadyExists_transitionsStateAndSetsEndedAtOnTerminalState() {
        UUID runId = UUID.randomUUID();
        PipelineRun existing = new PipelineRun();
        existing.setJobNamespace("ns");
        existing.setJobName("etl-job");
        existing.setRunId(runId);
        existing.setState(RunState.RUNNING);
        when(pipelineRunRepository.findByRunId(runId)).thenReturn(Optional.of(existing));
        when(pipelineRunRepository.save(any(PipelineRun.class))).thenAnswer(inv -> inv.getArgument(0));

        Instant endTime = Instant.parse("2024-01-01T01:00:00Z");
        PipelineRun run = pipelineRunService.recordEvent("ns", "etl-job", runId, RunState.COMPLETED, endTime, null);

        assertThat(run.getState()).isEqualTo(RunState.COMPLETED);
        assertThat(run.getEndedAt()).isEqualTo(endTime);
    }

    @Test
    void recordEvent_whenFailureEventCarriesErrorMessage_persistsIt() {
        UUID runId = UUID.randomUUID();
        when(pipelineRunRepository.findByRunId(runId)).thenReturn(Optional.empty());
        when(pipelineRunRepository.save(any(PipelineRun.class))).thenAnswer(inv -> inv.getArgument(0));

        PipelineRun run = pipelineRunService.recordEvent("ns", "etl-job", runId, RunState.FAILED,
                Instant.now(), "connection reset");

        assertThat(run.getErrorMessage()).isEqualTo("connection reset");
        assertThat(run.getState()).isEqualTo(RunState.FAILED);
    }
}
