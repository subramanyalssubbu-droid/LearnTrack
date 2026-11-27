package service;

import model.Task;

@FunctionalInterface
public interface TaskFilter {
    boolean matches(Task task);
}
