# Performance

- You must optimize only with clear evidence
- You must use repository projections (`findById(id, Response.class)`, `query.as(Response.class)`) instead of loading and mapping entities
- You must paginate list endpoints with `Pageable`
