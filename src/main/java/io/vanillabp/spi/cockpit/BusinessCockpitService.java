package io.vanillabp.spi.cockpit;

import java.util.Map;
import java.util.Optional;

import io.vanillabp.spi.cockpit.usertask.UserTask;

/**
 * A service to interact with the business cockpit.
 * <p>
 * Injecting it is optional: a workflow service which never reports a change of its own does
 * not need it, and asking for it is what makes it exist.
 * <p>
 * Three things hold for everything this service does.
 * <p>
 * Nothing is sent while the caller waits. What is reported is written into VanillaBP's outbox
 * inside the caller's transaction and sent once that transaction committed. So nothing is
 * reported for a change which was rolled back.
 * <p>
 * Repetitions are free. Several reports of the same task or workflow which are still waiting
 * collapse into one. Each report carries the state of its own moment, so the newest takes the
 * place of the one which still waits. An entry of the history is the exception: every one of them
 * arrives, see {@link #addToWorkflowHistory(Object, Map)}.
 * <p>
 * The BPMS is elected per workflow and not fixed. During a migration one workflow of a workflow
 * module may live in one BPMS and the next in another, and each is asked where it is.
 * <p>
 * The methods come in two shapes, and each one says below which transaction it works in. A
 * report needs the transaction which persists the change it is about, and it is refused without
 * one. A question takes part in the transaction which is running, and it gets one of VanillaBP's
 * own where nothing runs. So the answer sees what the caller changed and has not written yet,
 * and a caller outside a transaction is answered all the same.
 *
 * @param <WA> The workflow-aggregate-class
 */
public interface BusinessCockpitService<WA> {

  /**
   * Report that the aggregate changed, so that the workflow data the business cockpit holds
   * is updated.
   * <p>
   * The report is sent after the current transaction, and only if that transaction commits.
   * <p>
   * <i>Hint:</i> This updates the workflow data only, no user task. Use
   * {@link #aggregateChanged(Object, String...)} for the data of user tasks.
   * <p>
   * <b>Which transaction this works in.</b> The one running on the calling thread. The entry is
   * written into that transaction, which is what ties the report to the change. A thread which
   * carries no transaction is refused, with a message asking to open one.
   *
   * @param workflowAggregate The workflow's aggregate
   */
  void aggregateChanged(
      WA workflowAggregate);

  /**
   * Report that the aggregate changed, so that the user task data the business cockpit holds
   * is updated.
   * <p>
   * The report is sent after the current transaction, and only if that transaction commits.
   * <p>
   * <b>Which transaction this works in.</b> The one running on the calling thread, like the
   * report of the workflow data, and a thread carrying no transaction is refused the same way.
   * <p>
   * A task the BPMS does not name is left out, and the cockpit keeps the data it stored before.
   * It is not ended by this and it does not leave any list, because only the BPMS' own report
   * of an end does that. On a BPMS which publishes its tasks with a delay, a task of a workflow
   * started in this same transaction is such a task. A report right after a start is usually
   * sent by the BPMS' own listeners anyway.
   *
   * @param workflowAggregate The workflow's aggregate
   * @param userTaskIds The ids of the user tasks to update, or none for every user task
   *                    the BPMS currently holds for this aggregate
   */
  void aggregateChanged(
      WA workflowAggregate,
      String... userTaskIds);

  /**
   * Add an entry to the history of a workflow, for something which happened in the business.
   * <p>
   * The business cockpit records on its own which fields changed. Only the workflow module knows
   * what that means, for example "Credit check done, result: good". Such a sentence is what an
   * entry of this method holds.
   * <p>
   * This writes the entry and nothing else. If the data of the workflow changed too, call
   * {@link #aggregateChanged(Object)} as well.
   * <p>
   * Every entry arrives once. Two calls in one transaction leave two entries, unlike two reports
   * of a change. The entry is sent after the current transaction, and only if that transaction
   * commits. Entries of one running application are shown in the order of the calls, and entries
   * of several instances in the order of their clocks.
   * <p>
   * Everybody who sees the workflow in the business cockpit reads the entry. The texts are stored
   * until the workflow is deleted there, and nobody can change them. So write nothing into them
   * which not every reader may know.
   * <p>
   * A business cockpit older than version 1.1 has no history. The entry is dropped then. Over REST
   * a warning in the log of the application says so, over Kafka only the log of the business
   * cockpit does.
   * <p>
   * <b>Which transaction this works in.</b> The one running on the calling thread, like
   * {@link #aggregateChanged(Object)}. A thread carrying no transaction is refused.
   *
   * @param workflowAggregate The workflow's aggregate
   * @param texts What happened, as a text per language. The key is the language, for example
   *              <code>en</code>, as for a title. At least one text has to be there.
   * @throws IllegalArgumentException If there is no text in any language
   * @throws IllegalStateException If the aggregate has no id yet, for example in a method which
   *           builds it for a workflow the BPMS started
   */
  default void addToWorkflowHistory(
      WA workflowAggregate,
      Map<String, String> texts) {

    addToWorkflowHistory(workflowAggregate, texts, null);

  }

  /**
   * Add an entry to the history of a workflow and name the user who caused it. Everything else is
   * as for {@link #addToWorkflowHistory(Object, Map)}.
   *
   * @param workflowAggregate The workflow's aggregate
   * @param texts What happened, as a text per language. At least one text has to be there.
   * @param userId The id of the user who caused it, as the business cockpit knows them, or
   *               <code>null</code> where no user did
   * @throws IllegalArgumentException If there is no text in any language
   * @throws IllegalStateException If the aggregate has no id yet, for example in a method which
   *           builds it for a workflow the BPMS started
   */
  void addToWorkflowHistory(
      WA workflowAggregate,
      Map<String, String> texts,
      String userId);

  /**
   * Add an entry to the history of a user task, for something which happened in the business.
   * <p>
   * It works like {@link #addToWorkflowHistory(Object, Map)}. The entry is shown in the history of
   * the user task, and in the history of its workflow to everybody who sees the task there.
   * <p>
   * The entry is stored for the id as it is given. Nobody checks whether the task exists, because
   * that would be a question to the BPMS inside your transaction. An entry for an id the business
   * cockpit never hears of is seen by nobody.
   *
   * @param workflowAggregate The workflow's aggregate
   * @param texts What happened, as a text per language. The key is the language, for example
   *              <code>en</code>, as for a title. At least one text has to be there.
   * @param userTaskId The id of the user task
   * @throws IllegalArgumentException If there is no text in any language, or no id of a user task
   * @throws IllegalStateException If the aggregate has no id yet
   */
  default void addToUserTaskHistory(
      WA workflowAggregate,
      Map<String, String> texts,
      String userTaskId) {

    addToUserTaskHistory(workflowAggregate, texts, userTaskId, null);

  }

  /**
   * Add an entry to the history of a user task and name the user who caused it. Everything else is
   * as for {@link #addToUserTaskHistory(Object, Map, String)}.
   *
   * @param workflowAggregate The workflow's aggregate
   * @param texts What happened, as a text per language. At least one text has to be there.
   * @param userTaskId The id of the user task
   * @param userId The id of the user who caused it, as the business cockpit knows them, or
   *               <code>null</code> where no user did
   * @throws IllegalArgumentException If there is no text in any language, or no id of a user task
   * @throws IllegalStateException If the aggregate has no id yet
   */
  void addToUserTaskHistory(
      WA workflowAggregate,
      Map<String, String> texts,
      String userTaskId,
      String userId);

  /**
   * Get the details of a user task, as they would be sent to the business cockpit.
   * <p>
   * This is the one method which answers straight away. The BPMS is asked, the details
   * provider method of that task runs, and what it produced is returned. Nothing is reported
   * to the cockpit, and the workflow aggregate is not saved afterwards. A details provider
   * called this way is meant to read, not to change.
   * <p>
   * <b>Which transaction this works in.</b> The one running on the calling thread, and one of
   * VanillaBP's own where nothing runs. So a workflow service which changed its aggregate and
   * has not written it yet reads an answer built from that state. A caller outside a
   * transaction, say a REST controller showing a task, gets an answer as well.
   * <p>
   * Joining the caller's transaction has a downside too. A details provider which
   * changes the aggregate leaves that change where the caller will commit it, because a
   * persistence which writes the changes of a managed object by itself writes it there. A
   * provider reached by this method should read only.
   * <p>
   * <b>What an empty answer means.</b> That the BPMS said nothing about a task of that id. It
   * does not say the task is over.
   * <p>
   * Some BPMS answer from a separate store which they fill a little after the fact, so a task
   * created a moment ago is not in it yet. Camunda 8 works that way. The Process-Engine-API
   * answers from what the asking node was served, which leads to the same gap. On both of them a
   * living task reads like a task nobody knows. Camunda 7 asks its own engine inside the caller's
   * transaction, so there empty really is empty.
   * <p>
   * So read an empty answer as "no details right now" and keep what you already had. A caller
   * which turns it into "there is no such task", a REST endpoint answering 404 for instance,
   * says more than it was told, and the task it denies may be on somebody's screen in the
   * business cockpit while it does so. The end of a task is reported by the BPMS when it
   * happens, and that report is what tells the cockpit a task is done.
   *
   * @param workflowAggregate The workflow's aggregate
   * @param userTaskId The user-task's id
   * @return The user-task details, or empty where the BPMS said nothing about a task of that
   *         id belonging to this aggregate. Empty covers a task which ended and a task the
   *         BPMS has not published yet
   */
  Optional<UserTask> getUserTask(
      WA workflowAggregate,
      String userTaskId);

}
