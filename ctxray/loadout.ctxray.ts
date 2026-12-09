import { expect, rule, skill, suite, test } from "@mairwunnx/ctxray";

// The root rules file each harness reads.
const rootRules: Record<string, string> = {
  "claude-code": "CLAUDE.md",
  codex: "AGENTS.md",
  "gemini-cli": "GEMINI.md",
  opencode: "AGENTS.md",
  "cursor-cli": "AGENTS.md",
};

const skills = [skill("update-deps"), skill("update-minecraft")];

suite("loadout", () => {
  test.resolve("the root rules file loads for every file", async ({ harness, resolve }) => {
    const loadout = await resolve({ files: ["README.md", "build.gradle.kts"] });
    expect(loadout).loads(rule(rootRules[harness] ?? "AGENTS.md"));
  });

  test.resolve("both skills are listed", async ({ resolve }) => {
    const loadout = await resolve({});
    expect(loadout).lists(skills);
    expect(loadout).not.loads(skills);
  });

  test.assemble("a session starts with the root rules and both skills", async ({ harness, assemble }) => {
    const loadout = await assemble();
    expect(loadout).loads(rule(rootRules[harness] ?? "AGENTS.md"));
    expect(loadout).lists(skills);
  });
});
