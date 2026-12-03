# Login runbook: a private site behind Cloudflare Access

This runbook lists the owner steps to put a **separate, private** study site behind a login. It changes nothing in this repository by itself. Every step happens in your Cloudflare and hosting dashboards.

## Read this first

- Everything committed to this repository is **already public**. Putting the same pages behind a login protects nothing.
- The private site must be built from a **separate private repository**. This repository never reads from it, and the deploy workflow for the private site lives in the private repository, not here.
- Keep private notes, mock-interview logs and unpublished drafts out of this repository, even briefly. Anything committed here is public permanently.
- Never put secrets, paid course files or copied question lists in either repository.

Background and options: [SITE-HOSTING-DECISION.md](SITE-HOSTING-DECISION.md) section 4. The recommended option is A: Cloudflare Access in front of a second hostname.

## Before you start

You need:

1. A domain you own, for example `study.example.com`. The production `*.pages.dev` address cannot be protected by Access, so the private site needs a custom domain.
2. A Cloudflare account with the domain's DNS managed there. Access protects a public hostname only when its DNS is on Cloudflare.
3. A static host for the private site. Any host works because Access sits in front of it.
4. The private repository with its own build and deploy workflow.

Cloudflare's dashboard names change from time to time. If a menu below is missing, check Cloudflare's Zero Trust documentation for the current name.

## 1. Move the domain's DNS to Cloudflare

1. In Cloudflare, choose **Add a site** and enter your domain.
2. Pick a plan. The free plan is enough for DNS.
3. Cloudflare shows two nameservers. At your registrar, replace the current nameservers with these two.
4. Wait until Cloudflare reports the site as **Active**. This can take from a few minutes to a day.

Check: the site shows **Active** in Cloudflare.

## 2. Attach the custom hostname to the private site

1. In your static host's dashboard, add the hostname you chose, for example `study.example.com`, as a custom domain for the private site.
2. Create the DNS record the host asks for in Cloudflare **DNS**, usually a `CNAME` to the host's address.
3. Keep the record **proxied** (orange cloud) so traffic passes through Cloudflare.
4. Wait for the host to issue its certificate.

Check: `https://study.example.com` loads the private site. It is still open to everyone at this point, so deploy only a placeholder page until step 5 is done.

## 3. Create the Access application

1. Open **Zero Trust** from the Cloudflare dashboard. If you have never used it, create a team name and choose the free plan. Free covers up to 50 users.
2. Go to **Access > Applications** and choose **Add an application**.
3. Choose **Self-hosted**.
4. Give it a name, for example `Study site`.
5. Add the public hostname `study.example.com`, with no path so the whole site is covered.
6. Leave the session duration at the default unless you want shorter sessions.

## 4. Turn on one-time PIN login

A one-time PIN is no longer added automatically, so enable it once.

1. In Zero Trust, go to **Settings > Authentication**.
2. Under **Login methods**, add **One-time PIN**.
3. Back in the application, choose this method as an allowed login method.

With a one-time PIN, Cloudflare emails a short code to each allowed address. You can connect an identity provider later instead.

## 5. Write the allow rule

1. In the application, open **Policies** and add a policy named `Owner only`.
2. Set the action to **Allow**.
3. Under **Include**, choose **Emails** and enter your email address. Add other people only if they should see the private notes.
4. Save the policy. Access denies anyone who matches no allow policy.

Check: the application lists exactly one policy, and the include list holds only the addresses you meant.

## 6. Test in a private window

1. Open a private or incognito browser window.
2. Go to `https://study.example.com`. You should see the Cloudflare Access login page, not the site.
3. Enter your allowed email and the code sent to it. The private site should load.
4. In a second private window, try an email address that is **not** on the list. No code should arrive, and the site must stay closed.
5. Check that a direct request is also refused:

   ```powershell
   curl.exe -I https://study.example.com
   ```

   The response should be a redirect to the Access login, not `200 OK`.

If any check fails, leave the site closed and fix it before deploying real private content.

## 7. Deploy private content

Only after the tests pass:

1. Add the build and deploy workflow **in the private repository**.
2. Build the private site from that repository's own content.
3. Confirm the public site, built from this repository, still shows no private material.

## What this runbook does not do

- It adds no workflow to this repository and changes no account for you.
- It does not protect the public portal. The public site stays public by design.
- It does not add login to the portal app. Building login into the app is not recommended, as the hosting decision doc explains.
- It does not cover progress sync across devices. That is a deferred item, SITE-12.
