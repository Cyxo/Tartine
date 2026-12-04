package android.app.job;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tartine: the desktop host's job scheduler. Ported per-method from
 * aosp-frameworks-base/core/java/android/app/job/JobScheduler.java (AOSP):
 * the shell keeps one process-wide pending-job table keyed by job id, exactly
 * as the system service keys its job store. {@code schedule} records (or
 * replaces) the job and answers {@code RESULT_SUCCESS}; {@code cancel} and
 * {@code cancelAll} drop entries; the queries answer snapshots.
 *
 * <p>The device additionally dispatches due jobs to their
 * {@link JobService} through AlarmManager/JobSchedulerService. Tartine has no
 * background job dispatcher yet, so a scheduled job stays pending and its
 * service is never started. That missing piece is the dispatcher, not the
 * scheduler state: everything a guest reads back through this API is exactly
 * what it scheduled.
 */
public class JobScheduler {

    /** AOSP JobScheduler.java: RESULT_SUCCESS. */
    public static final int RESULT_SUCCESS = 1;
    /** AOSP JobScheduler.java: RESULT_FAILURE. */
    public static final int RESULT_FAILURE = 0;

    /** AOSP JobSchedulerService's one job store per process. */
    private static final Map<Integer, JobInfo> PENDING_JOBS =
            new LinkedHashMap<>();
    private static final Map<Integer, List<JobWorkItem>> PENDING_WORK =
            new LinkedHashMap<>();

    /** AOSP JobScheduler is created by the system service; the shell news one. */
    public JobScheduler() {
    }

    /** AOSP JobScheduler.schedule: enqueue or replace a job. */
    public int schedule(JobInfo arg0) {
        if (arg0 == null) {
            return RESULT_FAILURE;
        }
        synchronized (PENDING_JOBS) {
            PENDING_JOBS.put(arg0.getId(), arg0);
        }
        return RESULT_SUCCESS;
    }

    /** AOSP JobScheduler.enqueue: schedule with queued work items. */
    public int enqueue(JobInfo arg0, JobWorkItem arg1) {
        if (arg0 == null || arg1 == null) {
            return RESULT_FAILURE;
        }
        synchronized (PENDING_JOBS) {
            PENDING_JOBS.put(arg0.getId(), arg0);
            PENDING_WORK.computeIfAbsent(arg0.getId(),
                    key -> new ArrayList<>()).add(arg1);
        }
        return RESULT_SUCCESS;
    }

    /** AOSP JobScheduler.enqueue(JobInfo, JobWorkItem, int): priority ignored. */
    public int enqueue(JobInfo arg0, JobWorkItem arg1, int arg2) {
        return enqueue(arg0, arg1);
    }

    /** AOSP JobScheduler.cancel: drop the job with this id. */
    public void cancel(int arg0) {
        synchronized (PENDING_JOBS) {
            PENDING_JOBS.remove(arg0);
            PENDING_WORK.remove(arg0);
        }
    }

    /** AOSP JobScheduler.cancelAll: drop every job. */
    public void cancelAll() {
        synchronized (PENDING_JOBS) {
            PENDING_JOBS.clear();
            PENDING_WORK.clear();
        }
    }

    /** AOSP JobScheduler.getPendingJob: the pending job, or null. */
    public JobInfo getPendingJob(int arg0) {
        synchronized (PENDING_JOBS) {
            return PENDING_JOBS.get(arg0);
        }
    }

    /** AOSP JobScheduler.getAllPendingJobs: a snapshot of pending jobs. */
    public List<JobInfo> getAllPendingJobs() {
        synchronized (PENDING_JOBS) {
            return new ArrayList<>(PENDING_JOBS.values());
        }
    }

    /** AOSP JobScheduler.forNamespace: one shared store per process. */
    public JobScheduler forNamespace(String arg0) {
        return this;
    }

    /** AOSP JobScheduler.getNamespace. */
    public String getNamespace() {
        return null;
    }
}
