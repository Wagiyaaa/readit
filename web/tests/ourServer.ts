import type { FullConfig } from "@playwright/test";

/** Stops the run if another copy's server is answering on our port. */
export default async function checkServer(config: FullConfig) {
  const address = config.projects[0]?.use.baseURL;
  const answer = await (await fetch(`${address}/health`)).text();
  if (answer !== process.env.E2E_RUN_ID) {
    throw new Error(`The server at ${address} isn't ours. It answered: ${answer}`);
  }
}
