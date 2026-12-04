package v3optimized;

import java.util.concurrent.*;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

public class TaskTracker {
    public enum TaskStatus {
        QUEUED, RUNNING, COMPLETED, FAILED, CANCELLED
    }

    public static class TaskInfo {
        private final String taskId;
        private volatile TaskStatus status;
        private volatile int progress; // 0-100
        private volatile String result;
        private volatile String error;
        private volatile int attempts;
        private volatile Long finishedAt;

        public TaskInfo(String taskId) {
            this.taskId = taskId;
            this.status = TaskStatus.QUEUED;
            this.progress = 0;
        }

        public String getTaskId() { return taskId; }
        public TaskStatus getStatus() { return status; }
        public int getProgress() { return progress; }
        public String getResult() { return result; }
        public String getError() { return error; }
        public int getAttempts() { return attempts; }
        public Long getFinishedAt() { return finishedAt; }
    }

    private final Map<String, TaskInfo> tasks = new ConcurrentHashMap<>();
    private final Map<String, Future<?>> futures = new ConcurrentHashMap<>();
    private final ExecutorService executorService;

    private final LongSupplier clock;

    public TaskTracker(int numWorkers) {
        this(numWorkers, System::currentTimeMillis);
    }

    public TaskTracker(int numWorkers, LongSupplier clock) {
        this.executorService = Executors.newFixedThreadPool(numWorkers);
        this.clock = clock;
    }

    public interface TaskAction {
        String execute(TaskContext context) throws Exception;
    }

    public static class TaskContext {
        private final TaskInfo taskInfo;

        public TaskContext(TaskInfo taskInfo) {
            this.taskInfo = taskInfo;
        }

        public void setProgress(int progress) {
            if (progress < 0 || progress > 100) {
                throw new IllegalArgumentException("Progress must be between 0 and 100");
            }
            this.taskInfo.progress = progress;
        }

        public boolean isCancelled() {
            return Thread.currentThread().isInterrupted() || this.taskInfo.status == TaskStatus.CANCELLED;
        }

        public TaskInfo getTaskInfo() {
            return this.taskInfo;
        }
    }

    public String submitTask(TaskAction action, Consumer<TaskInfo> callback) {
        return submitTask(action, callback, 0);
    }

    // A failing action is retried up to maxRetries more times (progress restarts at 0);
    // the task fails only when the last attempt fails.
    public String submitTask(TaskAction action, Consumer<TaskInfo> callback, int maxRetries) {
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must be >= 0");
        }
        String taskId = UUID.randomUUID().toString();
        TaskInfo taskInfo = new TaskInfo(taskId);
        tasks.put(taskId, taskInfo);

        Future<?> future = executorService.submit(() -> {
            try {
                if (taskInfo.status == TaskStatus.CANCELLED) {
                    return;
                }
                taskInfo.status = TaskStatus.RUNNING;
                TaskContext context = new TaskContext(taskInfo);

                String result;
                while (true) {
                    taskInfo.attempts++;
                    try {
                        result = action.execute(context);
                        break;
                    } catch (InterruptedException e) {
                        throw e;
                    } catch (Exception e) {
                        if (taskInfo.attempts > maxRetries || context.isCancelled()) {
                            throw e;
                        }
                        taskInfo.progress = 0;
                    }
                }

                if (taskInfo.status == TaskStatus.CANCELLED || Thread.currentThread().isInterrupted()) {
                    taskInfo.status = TaskStatus.CANCELLED;
                } else {
                    taskInfo.result = result;
                    taskInfo.progress = 100;
                    taskInfo.status = TaskStatus.COMPLETED;
                }
                taskInfo.finishedAt = clock.getAsLong();
            } catch (InterruptedException e) {
                taskInfo.status = TaskStatus.CANCELLED;
                taskInfo.finishedAt = clock.getAsLong();
                Thread.currentThread().interrupt(); // Restore interrupted status
            } catch (Exception e) {
                taskInfo.error = e.getMessage();
                taskInfo.status = TaskStatus.FAILED;
                taskInfo.finishedAt = clock.getAsLong();
            } finally {
                futures.remove(taskId);
                if (callback != null) {
                    callback.accept(taskInfo);
                }
            }
        });

        futures.put(taskId, future);
        return taskId;
    }

    public TaskInfo getTaskInfo(String taskId) {
        return tasks.get(taskId);
    }

    public boolean cancelTask(String taskId) {
        TaskInfo info = tasks.get(taskId);
        if (info == null) return false;

        Future<?> future = futures.get(taskId);
        if (future != null) {
            info.status = TaskStatus.CANCELLED;
            info.finishedAt = clock.getAsLong();
            boolean cancelled = future.cancel(true);
            return cancelled;
        }
        return false;
    }

    // Forgets finished tasks (completed, failed or cancelled) that ended more than maxAgeMillis
    // ago and returns how many were removed. Running tasks are never removed.
    public int purgeFinished(long maxAgeMillis) {
        long now = clock.getAsLong();
        int removed = 0;
        for (Map.Entry<String, TaskInfo> entry : tasks.entrySet()) {
            Long finished = entry.getValue().finishedAt;
            if (finished != null && now - finished > maxAgeMillis) {
                tasks.remove(entry.getKey());
                removed++;
            }
        }
        return removed;
    }

    public void shutdown() {
        executorService.shutdownNow();
    }
}