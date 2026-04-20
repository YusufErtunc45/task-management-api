package com.taskmanagement.service;

import com.taskmanagement.dto.request.CreateCommentRequest;
import com.taskmanagement.dto.request.UpdateCommentRequest;
import com.taskmanagement.dto.response.CommentResponse;
import com.taskmanagement.entity.Comment;
import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.User;
import com.taskmanagement.exception.BadRequestException;
import com.taskmanagement.repository.CommentRepository;
import com.taskmanagement.repository.ProjectRepository;
import com.taskmanagement.repository.TaskRepository;
import com.taskmanagement.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ProjectRepository projectRepository;

    @InjectMocks
    private CommentService commentService;

    private User member;
    private User outsider;
    private Project project;
    private Task task;

    @BeforeEach
    void setUp() {
        member = new User();
        member.setId(2L);
        member.setUsername("member");

        outsider = new User();
        outsider.setId(99L);
        outsider.setUsername("outsider");

        User owner = new User();
        owner.setId(1L);

        project = new Project();
        project.setId(10L);
        project.setOwner(owner);
        project.setMembers(new ArrayList<>(List.of(member)));

        task = new Task();
        task.setId(9L);
        task.setProject(project);
        task.setCreator(owner);
        task.setAssignedTo(null);
    }

    @Test
    void addCommentForUser_taskIdMismatch_throwsBadRequest() {
        CreateCommentRequest req = CreateCommentRequest.builder().taskId(1L).content("x").build();
        assertThatThrownBy(() -> commentService.addCommentForUser(req, 9L, 2L, false))
                .isInstanceOf(BadRequestException.class);
        verify(commentRepository, never()).save(any());
    }

    @Test
    void addCommentForUser_nonMemberDenied() {
        CreateCommentRequest req = CreateCommentRequest.builder().content("x").build();
        when(taskRepository.findById(9L)).thenReturn(Optional.of(task));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> commentService.addCommentForUser(req, 9L, outsider.getId(), false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void addCommentForUser_member_success() {
        CreateCommentRequest req = CreateCommentRequest.builder().content("hello").build();
        when(taskRepository.findById(9L)).thenReturn(Optional.of(task));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(2L)).thenReturn(Optional.of(member));
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> {
            Comment c = invocation.getArgument(0);
            c.setId(100L);
            return c;
        });

        CommentResponse res = commentService.addCommentForUser(req, 9L, 2L, false);

        assertThat(res.id()).isEqualTo(100L);
        assertThat(res.content()).isEqualTo("hello");
        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    void getCommentsByTaskForUser_member_listsComments() {
        Comment c1 = new Comment();
        c1.setId(1L);
        c1.setContent("a");
        c1.setAuthor(member);
        c1.setTask(task);
        c1.setLikes(0);

        when(taskRepository.findById(9L)).thenReturn(Optional.of(task));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(taskRepository.existsById(9L)).thenReturn(true);
        when(commentRepository.findByTaskIdOrderByCreatedAtDesc(9L)).thenReturn(List.of(c1));

        List<CommentResponse> list = commentService.getCommentsByTaskForUser(9L, 2L, false);

        assertThat(list).hasSize(1);
        assertThat(list.get(0).content()).isEqualTo("a");
    }

    @Test
    void updateCommentForUser_author_success() {
        Comment c = new Comment();
        c.setId(50L);
        c.setContent("old");
        c.setAuthor(member);
        c.setTask(task);
        when(commentRepository.findById(50L)).thenReturn(Optional.of(c));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateCommentRequest up = UpdateCommentRequest.builder().content("new text").build();
        CommentResponse res = commentService.updateCommentForUser(50L, up, 2L, false);

        assertThat(res.content()).isEqualTo("new text");
    }

    @Test
    void updateCommentForUser_notAuthor_throwsAccessDenied() {
        User other = new User();
        other.setId(3L);
        Comment c = new Comment();
        c.setId(50L);
        c.setAuthor(other);
        c.setTask(task);
        when(commentRepository.findById(50L)).thenReturn(Optional.of(c));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        UpdateCommentRequest up = UpdateCommentRequest.builder().content("x").build();
        assertThatThrownBy(() -> commentService.updateCommentForUser(50L, up, 2L, false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void deleteCommentForUser_author_callsDelete() {
        Comment c = new Comment();
        c.setId(60L);
        c.setAuthor(member);
        c.setTask(task);
        when(commentRepository.findById(60L)).thenReturn(Optional.of(c));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(commentRepository.existsById(60L)).thenReturn(true);

        commentService.deleteCommentForUser(60L, 2L, false);

        verify(commentRepository).deleteById(60L);
    }

    @Test
    void likeCommentForUser_incrementsLikes() {
        Comment c = new Comment();
        c.setId(70L);
        c.setLikes(1);
        c.setTask(task);
        c.setAuthor(member);
        when(commentRepository.findById(70L)).thenReturn(Optional.of(c));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CommentResponse res = commentService.likeCommentForUser(70L, 2L, false);

        assertThat(res.likes()).isEqualTo(2);
    }

    @Test
    void unlikeCommentForUser_atZero_staysZero() {
        Comment c = new Comment();
        c.setId(71L);
        c.setLikes(0);
        c.setTask(task);
        c.setAuthor(member);
        when(commentRepository.findById(71L)).thenReturn(Optional.of(c));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CommentResponse res = commentService.unlikeCommentForUser(71L, 2L, false);

        assertThat(res.likes()).isEqualTo(0);
    }
}
