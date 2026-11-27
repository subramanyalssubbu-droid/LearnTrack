package repository;

import java.util.List;
import java.util.Optional;
import model.Task;

public interface TaskRepository {
    default Task save(Task task) { return saveAll(List.of(task)).get(0); }
    List<Task> saveAll(List<Task> tasks);
    Optional<Task> findById(int id);
    List<Task> findAll();
    void delete(int id);
}
