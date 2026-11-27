package service;

import java.util.Comparator;
import model.Task;

@FunctionalInterface
public interface SortStrategy extends Comparator<Task> {}
