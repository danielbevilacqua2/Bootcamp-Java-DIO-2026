# Relatório de Incidentes (Defeitos / Bugs)

| ID | CT / Requisito | Versão / Commit | Severidade | Prioridade | Status | Resumo |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| — | — | `v1.0.0` (pré-commit) | — | — | — | **Nenhum defeito de código de produção encontrado.** |

---

## Registro de Falso Positivo Descartado (Ceticismo Ativo — Modelo V)

- **Teste afetado na 1ª execução:** `GroqSpeechClientTest.naoDevePossuirChaveRealGroqHardcoded` (`CT-017` / `RI-002`).
- **Causa:** O próprio texto da anotação `@DisplayName` no arquivo de teste citava o prefixo literal `gsk_`, fazendo o teste de varredura acusar o próprio arquivo de teste.
- **Ação:** Ajustada a descrição do `@DisplayName` mantendo a varredura estrita em todos os arquivos de `src/`.
- **Reteste / Regressão (`mvn clean test`):** **34 testes executados, 0 falhas, 0 erros** — `BUILD SUCCESS`.
