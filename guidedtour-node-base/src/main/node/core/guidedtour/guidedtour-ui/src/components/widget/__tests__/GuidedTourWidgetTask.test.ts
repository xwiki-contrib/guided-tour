/**
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */

import { RESOLVER_PROVIDE } from "./i18nMock";
import GuidedTourWidgetTask from "../GuidedTourWidgetTask.vue";
import { flushPromises, mount } from "@vue/test-utils";
import { TourTaskStatus } from "@xwiki/contrib-guidedtour-api";
import { describe, expect, it, vi } from "vitest";
import { Suspense, defineComponent, h } from "vue";
import type {
  GuidedTourManager,
  TourTask,
} from "@xwiki/contrib-guidedtour-api";

vi.mock("@xwiki/platform-localization-adapter-vue", () => import("./i18nMock"));

function createGuidedTourManager(): GuidedTourManager {
  return {
    skipTask: vi.fn().mockResolvedValue(undefined),
    setTaskStatus: vi.fn().mockResolvedValue(undefined),
    getSteps: vi.fn().mockResolvedValue([]),
    startTask: vi.fn().mockResolvedValue(undefined),
  } as unknown as GuidedTourManager;
}

function createTask(status: TourTaskStatus): TourTask {
  return { id: "task1", title: "Task 1", order: 1, status };
}

/**
 * Mount the task and wait for it to be ready. The component is async (it fetches the tasks it depends on), so it is
 * mounted in a Suspense, like in the widget.
 */
async function mountTask(
  task: TourTask,
  guidedTourManager: GuidedTourManager,
  errorHandler?: (error: unknown) => void,
) {
  const wrapper = mount(
    defineComponent({
      render: () =>
        h(Suspense, null, {
          default: () => h(GuidedTourWidgetTask, { task, tourId: "tour1" }),
        }),
    }),
    {
      global: {
        provide: { GuidedTourManager: guidedTourManager, ...RESOLVER_PROVIDE },
        config: { errorHandler },
      },
    },
  );
  await flushPromises();
  return wrapper.findComponent(GuidedTourWidgetTask);
}

type TaskWrapper = Awaited<ReturnType<typeof mountTask>>;

/**
 * Click on the task, which starts it.
 */
async function clickTask(wrapper: TaskWrapper) {
  await wrapper.find(".guidedtour-widget-item-main").trigger("click");
}

function isWaiting(wrapper: TaskWrapper) {
  return !wrapper.find(".fa-circle-notch").classes("transparent");
}

/**
 * Make the given method of the manager wait until the test resolves or rejects it.
 */
function holdCall(
  guidedTourManager: GuidedTourManager,
  method: "getSteps" | "skipTask" | "setTaskStatus",
) {
  let resolveCall: () => void = () => {};
  let rejectCall: (error: Error) => void = () => {};
  const promise = new Promise((resolve, reject) => {
    resolveCall = () => resolve(undefined);
    rejectCall = reject;
  });
  vi.mocked(guidedTourManager[method]).mockReturnValue(promise as never);
  return {
    resolve: () => resolveCall(),
    reject: (error: Error) => rejectCall(error),
  };
}

describe("GuidedTourWidgetTask", () => {
  it("skips a task left to do, without starting it", async () => {
    const guidedTourManager = createGuidedTourManager();
    const task = createTask(TourTaskStatus.TODO);
    const wrapper = await mountTask(task, guidedTourManager);

    await wrapper.find(".post-btn").trigger("click");
    await flushPromises();

    expect(guidedTourManager.skipTask).toHaveBeenCalledExactlyOnceWith(task);
    expect(guidedTourManager.setTaskStatus).not.toHaveBeenCalled();
    // The click must not start the task.
    expect(guidedTourManager.startTask).not.toHaveBeenCalled();
  });

  it.each(Object.values(TourTaskStatus))(
    "shows the status %s of the task",
    async (status) => {
      const wrapper = await mountTask(
        createTask(status),
        createGuidedTourManager(),
      );

      expect(wrapper.classes()).toContain(`task-${status}`);
    },
  );

  it("resets a task that is done", async () => {
    const guidedTourManager = createGuidedTourManager();
    const task = createTask(TourTaskStatus.DONE);
    const wrapper = await mountTask(task, guidedTourManager);

    await wrapper.find(".post-btn").trigger("click");
    await flushPromises();

    expect(guidedTourManager.setTaskStatus).toHaveBeenCalledExactlyOnceWith(
      task,
      TourTaskStatus.TODO,
    );
    expect(guidedTourManager.skipTask).not.toHaveBeenCalled();
  });

  it.each([
    ["skipping", TourTaskStatus.TODO, "skipTask"],
    ["resetting", TourTaskStatus.DONE, "setTaskStatus"],
  ] as const)(
    "shows a spinner while %s the task",
    async (_description, status, method) => {
      const guidedTourManager = createGuidedTourManager();
      const call = holdCall(guidedTourManager, method);
      const wrapper = await mountTask(createTask(status), guidedTourManager);

      await wrapper.find(".post-btn").trigger("click");
      expect(isWaiting(wrapper)).toBe(true);

      call.resolve();
      await flushPromises();
      expect(isWaiting(wrapper)).toBe(false);
    },
  );

  it("shows a spinner while fetching the steps of the task", async () => {
    const guidedTourManager = createGuidedTourManager();
    const getSteps = holdCall(guidedTourManager, "getSteps");
    const wrapper = await mountTask(
      createTask(TourTaskStatus.TODO),
      guidedTourManager,
    );

    await clickTask(wrapper);
    expect(isWaiting(wrapper)).toBe(true);
    expect(guidedTourManager.startTask).not.toHaveBeenCalled();

    getSteps.resolve();
    await flushPromises();
    expect(isWaiting(wrapper)).toBe(false);
  });

  it("starts the task once its steps are fetched", async () => {
    const guidedTourManager = createGuidedTourManager();
    const task = createTask(TourTaskStatus.TODO);
    const wrapper = await mountTask(task, guidedTourManager);

    await clickTask(wrapper);
    await flushPromises();

    expect(guidedTourManager.startTask).toHaveBeenCalledExactlyOnceWith(
      task,
      false,
    );
  });

  it("doesn't start the task when its steps can't be fetched", async () => {
    const guidedTourManager = createGuidedTourManager();
    const getSteps = holdCall(guidedTourManager, "getSteps");
    // The component doesn't handle the error (the user gets no feedback yet), so let Vue ignore it instead of failing
    // the test run.
    const wrapper = await mountTask(
      createTask(TourTaskStatus.TODO),
      guidedTourManager,
      () => {},
    );

    await clickTask(wrapper);
    getSteps.reject(new Error("Failed"));
    await flushPromises();

    expect(isWaiting(wrapper)).toBe(false);
    expect(guidedTourManager.startTask).not.toHaveBeenCalled();
  });

  it.each([
    [TourTaskStatus.TODO, "guidedtour.widget.task.skip [Task 1]"],
    [TourTaskStatus.DONE, "guidedtour.widget.task.reset [Task 1]"],
  ])("names the button acting on a task that is %s", async (status, label) => {
    const wrapper = await mountTask(
      createTask(status),
      createGuidedTourManager(),
    );
    await flushPromises();

    expect(wrapper.find(".post-btn").attributes("aria-label")).toBe(label);
  });

  it.each([
    [TourTaskStatus.TODO, "Task 1"],
    [TourTaskStatus.DONE, "Task 1 guidedtour.widget.status.done"],
    [TourTaskStatus.SKIPPED, "Task 1 guidedtour.widget.status.skipped"],
  ])(
    "tells the assistive technologies that the task is %s",
    async (status, text) => {
      const wrapper = await mountTask(
        createTask(status),
        createGuidedTourManager(),
      );
      await flushPromises();

      expect(wrapper.find(".guidedtour-widget-item-main").text()).toBe(text);
    },
  );
});
