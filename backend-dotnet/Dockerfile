# Dockerfile chuẩn để đưa Backend ASP.NET Core Web API lên mạng (Render.com / Railway / Fly.io)
FROM mcr.microsoft.com/dotnet/sdk:9.0 AS build
WORKDIR /src
COPY . .
# Tự động biên dịch theo SDK trên container đám mây
RUN sed -i 's|<TargetFramework>.*</TargetFramework>|<TargetFramework>net9.0</TargetFramework>|g' StudentTimetable.Api.csproj \
    && dotnet publish StudentTimetable.Api.csproj -c Release -o /app/publish

FROM mcr.microsoft.com/dotnet/aspnet:9.0 AS final
WORKDIR /app
COPY --from=build /app/publish .
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["dotnet", "StudentTimetable.Api.dll"]
