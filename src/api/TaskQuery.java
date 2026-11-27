package api;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import model.Priority;
import service.SortStrategy;
import service.TaskFilter;
import service.TaskFilters;
import service.TaskSorts;

public final class TaskQuery {
    private final List<TaskFilter> filters;
    private final SortStrategy sort;
    private final int page;
    private final int pageSize;

    private TaskQuery(Builder builder) {
        filters = List.copyOf(builder.filters);
        sort = builder.sort;
        page = builder.page;
        pageSize = builder.pageSize;
    }

    public List<TaskFilter> filters() { return filters; }
    public SortStrategy sort() { return sort; }
    public int page() { return page; }
    public int pageSize() { return pageSize; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private final List<TaskFilter> filters = new ArrayList<>();
        private SortStrategy sort = new TaskSorts.ById();
        private int page = 1;
        private int pageSize = 20;

        private Builder() {}

        public Builder filter(TaskFilter value) { filters.add(Objects.requireNonNull(value)); return this; }
        public Builder completed(boolean value) { return filter(new TaskFilters.ByCompletion(value)); }
        public Builder priority(Priority value) { return filter(new TaskFilters.ByPriority(Objects.requireNonNull(value))); }
        public Builder dueBy(LocalDate value) { return filter(new TaskFilters.DueBy(Objects.requireNonNull(value))); }
        public Builder parentId(int value) { return filter(new TaskFilters.ByParent(value)); }
        public Builder search(String value) { return filter(new TaskFilters.Search(value)); }
        public Builder sort(SortStrategy value) { sort = Objects.requireNonNull(value); return this; }
        public Builder page(int value) { page = value; return this; }
        public Builder pageSize(int value) { pageSize = value; return this; }
        public TaskQuery build() { return new TaskQuery(this); }
    }
}
