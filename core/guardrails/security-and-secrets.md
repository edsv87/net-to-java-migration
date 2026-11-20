---
name: security-and-secrets
description: No secrets in artifacts, and security behaviour is migrated deliberately.
applyTo: ["**"]
---

# Guardrail: security and secrets

- Never write secrets, tokens, connection strings with credentials, private keys or personal data into code, tests, documentation, logs, state files or commit messages. If you find them in the .NET source, reference their location only and flag them to the human.
- Use placeholders and the platform secret store. Test data is synthetic.
- Authentication, authorisation, input validation, output encoding, cryptography and auditing behaviour are features. Inventory them, map them, and test them. Do not drop a control because the Java framework "does it by default" without verifying.
- Do not weaken cryptography. Replace deprecated algorithms only through a recorded, approved deviation.
- Check new dependencies for maintenance status and known vulnerabilities before adding them; prefer widely used, actively maintained libraries.
- Follow OWASP Top 10 practices in new code (injection, access control, deserialisation, SSRF, logging of sensitive data).
