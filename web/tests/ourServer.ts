import type { FullConfig } from "@playwright/test";

/** `/health` answers before the search index is ready. */
async function waitForSearch(address: string) {
  const giveUpAt = Date.now() + 60_000;
  while ((await fetch(`${address}/api/search?q=seed`)).status !== 200) {
    if (Date.now() > giveUpAt) throw new Error("Search didn't start within a minute");
    await new Promise((resolve) => setTimeout(resolve, 200));
  }
}

async function checkSite(address: string) {
  const answer = await (await fetch(`${address}/health`)).text();
  if (answer !== process.env.E2E_RUN_ID) {
    throw new Error(`The server at ${address} isn't ours. It answered: ${answer}`);
  }
  await waitForSearch(address);
}

/** Stops the run if another copy's server is answering on one of our ports. */
export default async function checkServer(config: FullConfig) {
  const addresses = new Set(config.projects.map(({ use }) => use.baseURL as string));
  await Promise.all([...addresses].map(checkSite));
}
