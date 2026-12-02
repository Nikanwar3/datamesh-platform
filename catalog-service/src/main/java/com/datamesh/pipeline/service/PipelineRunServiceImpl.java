package com.datamesh.pipeline.service;

import com.datamesh.common.exception.ResourceNotFoundException;
import com.datamesh.events.outbox.domain.AggregateType;
import com.datamesh.events.outbox.service.OutboxEventPublisher;
import com.datamesh.pipeline.domain.PipelineRun;
import com.datamesh.pipeline.domain.RunState;
import com.datamesh.pipeline.dto.PipelineRunResponse;
import com.datamesh.pipeline.repository.PipelineRunRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class PipelineRunServiceImpl implements PipelineRunService {

    private final PipelineRunRepository pipelineRunRepository;
    private final OutboxEventPublisher outboxEventPublisher;

    @Override
    public PipelineRun recordEvent(String jobNamespace, String jobName, UUID runId, RunState state,
                                    Instant eventTime, String errorMessage) {
        PipelineRun run = pipelineRunRepository.findByRunId(runId).orElseGet(() -> {
            PipelineRun created = new PipelineRun();
            created.setJobNamespace(jobNamespace);
            created.setJobName(jobName);
            created.setRunId(runId);
            created.setState(RunState.STARTED);
            created.setStartedAt(eventTime);
            return created;
        });

        run.setState(state);
        if (state == RunState.COMPLETED || state == RunState.FAILED || state == RunState.ABORTED) {
            run.setEndedAt(eventTime);
        }
        if (errorMessage != null) {
            run.setErrorMessage(errorMessage);
        }
        PipelineRun saved = pipelineRunRepository.save(run);
        outboxEventPublisher.enqueue(AggregateType.PIPELINE, saved.getId(), "PIPELINE_RUN_" + state, Map.of(
                "jobNamespace", saved.getJobNamespace(),
                "jobName", saved.getJobName(),
                "runId", saved.getRunId(),
                "state", saved.getState()
        ));
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public PipelineRunResponse getById(UUID id) {
        return pipelineRunRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.of("PipelineRun", id));
    }

    @Override
    @Transactional(readOnly = true)
    public PipelineRunResponse getByRunId(UUID runId) {
        return pipelineRunRepository.findByRunId(runId)
                .map(this::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.of("PipelineRun", runId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PipelineRunResponse> search(String jobNamespace, String jobName, Pageable pageable) {
        return pipelineRunRepository.findByJobNamespaceAndJobName(jobNamespace, jobName, pageable)
                .map(this::toResponse);
    }

    private PipelineRunResponse toResponse(PipelineRun run) {
        return new PipelineRunResponse(
                run.getId(), run.getJobNamespace(), run.getJobName(), run.getRunId(),
                run.getState(), run.getStartedAt(), run.getEndedAt(), run.getErrorMessage());
    }
}
